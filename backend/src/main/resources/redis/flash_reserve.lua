-- KEYS[1] là mã giữ suất; các key sau là số lượt checkout đang giữ của từng item.
-- ARGV gồm customerId, TTL, sau đó là remaining, đã mua, limit, quantity cho mỗi item.
if redis.call('EXISTS', KEYS[1]) == 1 then return 1 end
local customer = ARGV[1]
local ttl = tonumber(ARGV[2])
local time = redis.call('TIME')
local now = tonumber(time[1])
for i = 2, #KEYS do
    local offset = 3 + (i - 2) * 4
    local remaining = tonumber(ARGV[offset])
    local bought = tonumber(ARGV[offset + 1])
    local limit = tonumber(ARGV[offset + 2])
    local quantity = tonumber(ARGV[offset + 3])
    local held = 0
    local heldByCustomer = 0
    local entries = redis.call('HGETALL', KEYS[i])
    for j = 1, #entries, 2 do
        local buyer, amount, expires = string.match(entries[j + 1], '^([^|]+)|(%d+)|(%d+)$')
        if expires and tonumber(expires) > now then
            held = held + tonumber(amount)
            if buyer == customer then heldByCustomer = heldByCustomer + tonumber(amount) end
        else
            redis.call('HDEL', KEYS[i], entries[j])
        end
    end
    if remaining - held < quantity or bought + heldByCustomer + quantity > limit then return 0 end
end
for i = 2, #KEYS do
    local offset = 3 + (i - 2) * 4
    local quantity = tonumber(ARGV[offset + 3])
    redis.call('HSET', KEYS[i], KEYS[1], customer .. '|' .. quantity .. '|' .. (now + ttl))
    redis.call('EXPIRE', KEYS[i], ttl * 2)
    redis.call('HSET', KEYS[1], KEYS[i], '1')
end
redis.call('HSET', KEYS[1], 'customer', customer)
redis.call('EXPIRE', KEYS[1], ttl)
return 1
