-- Script para iniciar uma partida
-- Data última atualização: 11/12/2026

-- KEYS[1]=room:{id}
-- KEYS[2]=room:{id}:players
-- KEYS[3]=room:{id}:match:{matchId}
-- KEYS[4]=room:{id}:matches
-- ARGV[1]=userId
-- ARGV[2]=matchId
-- ARGV[3]=palavra
-- ARGV[4]=agora
-- ARGV[5]=vidas iniciais
-- ARGV[6]=mínimo de jogadores
-- ARGV[7]=TTL (s)

local function err(code) return cjson.encode({error = code}) end

if redis.call('EXISTS', KEYS[1]) == 0 then return err('ROOM_NOT_FOUND') end
if redis.call('HEXISTS', KEYS[2], ARGV[1]) == 0 then return err('NOT_IN_ROOM') end
if redis.call('HGET', KEYS[1], 'creatorId') ~= ARGV[1] then return err('NOT_ROOM_CREATOR') end
if redis.call('HGET', KEYS[1], 'status') == 'PLAYING' then return err('GAME_IN_PROGRESS') end

local players = redis.call('HGETALL', KEYS[2])
if #players / 2 < tonumber(ARGV[6]) then return err('NOT_ENOUGH_PLAYERS') end

redis.call('DEL', KEYS[3])
local wordState = string.rep('_', string.len(ARGV[3]))
redis.call('HSET', KEYS[3], 'matchId', ARGV[2], 'word', ARGV[3], 'wordState', wordState, 'guessed', '',
    'startedAt', ARGV[4], 'startedBy', ARGV[1])
for i = 1, #players, 2 do
    redis.call('HSET', KEYS[3], 'name:' .. players[i], players[i + 1], 'score:' .. players[i], 0, 'lives:' .. players[i], ARGV[5])
end

redis.call('HSET', KEYS[1], 'status', 'PLAYING')
redis.call('HSET', KEYS[1], 'currentMatchId', ARGV[2])
if KEYS[4] then redis.call('LPUSH', KEYS[4], ARGV[2]) end

local seq = redis.call('HINCRBY', KEYS[1], 'seq', 1)
for i = 1, 3 do redis.call('EXPIRE', KEYS[i], ARGV[7]) end
if KEYS[4] then redis.call('EXPIRE', KEYS[4], ARGV[7]) end

return cjson.encode({ok = true, seq = seq})
