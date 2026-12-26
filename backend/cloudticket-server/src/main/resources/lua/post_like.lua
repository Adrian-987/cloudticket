-- KEYS[1] = cloudticket:post:like:{postId}
-- KEYS[2] = cloudticket:hot:posts
-- ARGV[1] = userId, ARGV[2] = postId
redis.call('SADD', KEYS[1], ARGV[1])
redis.call('ZINCRBY', KEYS[2], 1, ARGV[2])
return 1
