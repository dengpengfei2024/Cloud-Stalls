-- KEYS[1] = coupon:stock:{couponId}
-- KEYS[2] = coupon:user:count:{couponId}（Hash: userId -> 已领数量）
-- ARGV[1] = userId, ARGV[2] = perUserLimit
-- 返回：1 成功；0 已领完；-1 未初始化；-2 超出限领
local stock = tonumber(redis.call('GET', KEYS[1]) or '-1')
if stock < 0 then
    return -1
end
local count = tonumber(redis.call('HGET', KEYS[2], ARGV[1]) or '0')
if count + 1 > tonumber(ARGV[2]) then
    return -2
end
if stock <= 0 then
    return 0
end
redis.call('DECR', KEYS[1])
redis.call('HINCRBY', KEYS[2], ARGV[1], 1)
return 1