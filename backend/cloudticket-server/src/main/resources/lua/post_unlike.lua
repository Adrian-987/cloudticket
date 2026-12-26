-- KEYS[1] = post:like:{postId}  KEYS[2] = hot:posts
-- ARGV[1] = userId  ARGV[2] = postId
redis.call('SREM', KEYS[1], ARGV[1])
local score = redis.call('ZINCRBY', KEYS[2], -1, ARGV[2])
if tonumber(score) <= 0 then
    redis.call('ZREM', KEYS[2], ARGV[2])
end
return 1
