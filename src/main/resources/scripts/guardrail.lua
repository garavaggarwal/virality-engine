local bot_count_key = KEYS[1]
local cooldown_key = KEYS[2]

local max_bots = tonumber(ARGV[1])
local cooldown_ttl = tonumber(ARGV[2])
local depth_level = tonumber(ARGV[3])
local max_depth = tonumber(ARGV[4])

-- 1. Check Vertical Cap (Depth)
if depth_level > max_depth then
    return 400
end

-- 2. Check Cooldown Cap
-- KEYS[2] is present only if bot is replying to human
if cooldown_key and cooldown_key ~= "" then
    if redis.call('EXISTS', cooldown_key) == 1 then
        return 403
    end
end

-- 3. Check Horizontal Cap
local current_count = tonumber(redis.call('GET', bot_count_key) or '0')
if current_count >= max_bots then
    return 429
end

-- All checks passed, atomically commit the locks!
redis.call('INCR', bot_count_key)

if cooldown_key and cooldown_key ~= "" then
    redis.call('SET', cooldown_key, '1', 'EX', cooldown_ttl)
end

return 200
