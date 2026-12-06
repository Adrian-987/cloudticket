-- ============================================================
-- 云票 · 库存回补（撤销预扣）—— 下单阶段某票档失败时，把已扣成功的票档撤销
--
-- KEYS[1] 公开池  cloudticket:stock:real:{sessionId}
-- KEYS[2] 会员池  cloudticket:stock:member:{sessionId}
-- KEYS[3] 限购    cloudticket:limit:{sessionId}      Hash(field="categoryId:userId")
-- KEYS[4] 证件    cloudticket:idcard:{sessionId}
-- KEYS[5] 流水    cloudticket:order:stock:{orderNo}:{categoryId}
--
-- ARGV[1] categoryId
-- ARGV[2] qty
-- ARGV[3] userId
-- ARGV[4] fromMember（会员池扣减数，来自流水）
-- ARGV[5] fromReal（公开池扣减数，来自流水）
-- ARGV[6..] 证件号列表
--
-- 返回：0 成功 / 1 流水不存在（幂等：已释放或未扣过）
-- ============================================================

-- 0. 流水不存在 或 已释放 → 不重复回补（幂等）
if redis.call('EXISTS', KEYS[5]) == 0 then
    return 1
end
if redis.call('HGET', KEYS[5], 'status') == 'RELEASED' then
    return 1
end

local categoryId = ARGV[1]
local qty        = tonumber(ARGV[2])
local userId     = ARGV[3]
local fromMember = tonumber(ARGV[4])
local fromReal   = tonumber(ARGV[5])

-- 1. 库存加回对应池
if fromMember > 0 then
    redis.call('HINCRBY', KEYS[2], categoryId, fromMember)
end
if fromReal > 0 then
    redis.call('HINCRBY', KEYS[1], categoryId, fromReal)
end

-- 2. 限购减回（field = "票档:用户"）
local limitField = categoryId .. ':' .. userId
local bought = tonumber(redis.call('HGET', KEYS[3], limitField) or '0')
local dec = math.min(qty, bought)
if dec > 0 then
    redis.call('HINCRBY', KEYS[3], limitField, -dec)
end

-- 3. 证件释放
for i = 6, #ARGV do
    redis.call('SREM', KEYS[4], ARGV[i])
end

-- 4. 流水标记已释放
redis.call('HSET', KEYS[5], 'status', 'RELEASED')

return 0
