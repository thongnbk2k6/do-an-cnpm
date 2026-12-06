-- Lệnh trả suất chạy lặp an toàn. Khi lease hết hạn, dữ liệu giữ tự hết hạn.
if redis.call('EXISTS', KEYS[1]) == 0 then return 0 end
local entries = redis.call('HGETALL', KEYS[1])
for i = 1, #entries, 2 do
    local key = entries[i]
    if key ~= 'customer' and redis.call('EXISTS', key) == 1 then
        redis.call('HDEL', key, KEYS[1])
    end
end
redis.call('DEL', KEYS[1])
return 1
