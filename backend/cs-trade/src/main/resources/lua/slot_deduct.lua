-- KEYS[1] = stock:slot:{slotId}
-- KEYS[2] = stock:slot:{slotId}:user
-- ARGV[1] = userId, ARGV[2] = quantity, ARGV[3] = perUserLimit
-- 返回：1 成功；0 库存不足；-1 未初始化；-2 超出限购
local stock = redis.call('GET', KEYS[1])
if not stock then
    return -1
end
local bought = tonumber(redis.call('HGET', KEYS[2], ARGV[1]) or '0')
if bought + tonumber(ARGV[2]) > tonumber(ARGV[3]) then
    return -2
end
if tonumber(stock) < tonumber(ARGV[2]) then
    return 0
end
redis.call('DECRBY', KEYS[1], ARGV[2])
redis.call('HINCRBY', KEYS[2], ARGV[1], ARGV[2])
return 1