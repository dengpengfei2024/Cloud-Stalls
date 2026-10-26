-- KEYS[1] = stock:slot:{slotId}
-- KEYS[2] = stock:slot:{slotId}:user
-- ARGV[1] = quantity, ARGV[2] = userId
-- 回滚库存与用户已购计数（幂等：库存 key 已过期则跳过）
if redis.call('EXISTS', KEYS[1]) == 1 then
    redis.call('INCRBY', KEYS[1], ARGV[1])
end
local bought = tonumber(redis.call('HGET', KEYS[2], ARGV[2]) or '0')
if bought > 0 then
    redis.call('HINCRBY', KEYS[2], ARGV[2], -ARGV[1])
end
return 1