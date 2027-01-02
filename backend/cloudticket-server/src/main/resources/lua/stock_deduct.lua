-- ============================================================
-- 云票 · 双池库存扣减（单脚本原子完成：限购 → 证件 → 池路由 → 扣减 → 流水）
--
-- KEYS[1] 公开池  cloudticket:stock:real:{sessionId}      Hash(categoryId -> 余量)
-- KEYS[2] 会员池  cloudticket:stock:member:{sessionId}    Hash(categoryId -> 余量)
-- KEYS[3] 限购    cloudticket:limit:{sessionId}           Hash(票档:用户 -> 已购数)
-- KEYS[4] 证件    cloudticket:idcard:{sessionId}          Set(证件号)
-- KEYS[5] 流水    cloudticket:order:stock:{orderNo}:{categoryId} Hash
--
-- ARGV[1] categoryId
-- ARGV[2] qty
-- ARGV[3] userId
-- ARGV[4] isVip    "1"=会员 / "0"=普通
-- ARGV[5] limitPerUser
-- ARGV[6] sessionId
-- ARGV[7] nowMillis
-- ARGV[8] saleEndMillis 场次停售时间戳（毫秒）
-- ARGV[9..] 证件号列表（数量必须等于 qty，实名一人一票）
--
-- 返回码：
--   0 成功
--   1 库存不足（公开池不足；会员跨池后仍不足也归此）
--   2 超出限购
--   3 证件已购买过该场次
--   4 停售时间无效或证件数不匹配
--   5 库存未装载（场次未开售/Redis 丢数据）
--   6 已停售
-- ============================================================

local categoryId   = ARGV[1]
local qty          = tonumber(ARGV[2])
local userId       = ARGV[3]
local isVip        = (ARGV[4] == '1')
local limitPerUser = tonumber(ARGV[5])
local sessionId    = ARGV[6]
local nowMillis    = ARGV[7]
local saleEndMillis = tonumber(ARGV[8])

-- 在写入前校验，防止请求在 Java 校验后跨过停售时刻
if not saleEndMillis or saleEndMillis ~= math.floor(saleEndMillis) or (#ARGV - 8) ~= qty then
    return 4
end
local now = redis.call('TIME')
local currentMillis = tonumber(now[1]) * 1000 + math.floor(tonumber(now[2]) / 1000)
if currentMillis >= saleEndMillis then
    return 6
end

-- 1. 库存未装载（防"没开售却卖出去"）
if redis.call('EXISTS', KEYS[1]) == 0 then
    return 5
end

-- 2. 限购校验（票档级：field = "categoryId:userId"，A档/ B档 各算各的）
local limitField = categoryId .. ':' .. userId
local bought = tonumber(redis.call('HGET', KEYS[3], limitField) or '0')
if bought + qty > limitPerUser then
    return 2
end

-- 3. 证件判重（本场次已购过的证件不能再买）
for i = 9, #ARGV do
    if redis.call('SISMEMBER', KEYS[4], ARGV[i]) == 1 then
        return 3
    end
end

-- 4. 双池路由
--    会员：先扣会员池，不足部分转公开池
--    普通：只能扣公开池（会员池专享，普通不可见）
local memberHave = tonumber(redis.call('HGET', KEYS[2], categoryId) or '0')
local realHave   = tonumber(redis.call('HGET', KEYS[1], categoryId) or '0')

local fromMember, fromReal = 0, 0
if isVip then
    fromMember = math.min(qty, memberHave)
    fromReal   = qty - fromMember
else
    fromReal   = qty
end

if fromReal > realHave then
    return 1
end

-- 5. 原子扣减
if fromMember > 0 then
    redis.call('HINCRBY', KEYS[2], categoryId, -fromMember)
end
if fromReal > 0 then
    redis.call('HINCRBY', KEYS[1], categoryId, -fromReal)
end

-- 6. 记录限购 + 证件
redis.call('HINCRBY', KEYS[3], limitField, qty)
for i = 9, #ARGV do
    redis.call('SADD', KEYS[4], ARGV[i])
end

-- 7. 停售后再保留一天，供临近停售时下单的 MQ 消费和对账使用
redis.call('HSET', KEYS[5],
        'sessionId', sessionId,
        'categoryId', categoryId,
        'qty', qty,
        'memberQty', fromMember,
        'realQty', fromReal,
        'userId', userId,
        'status', 'DEDUCTED',
        'idCards', table.concat(ARGV, ',', 9, #ARGV),
        'saleEndMillis', ARGV[8],
        'time', nowMillis)
redis.call('PEXPIREAT', KEYS[5], saleEndMillis + 24 * 60 * 60 * 1000)

return 0
