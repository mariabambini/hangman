-- Script para entrar na sala
-- Data última atualização: 10/12/2026

-- KEYS[1]=room:{id}
-- KEYS[2]=room:{id}:players
-- KEYS[3]=user:{userId}:room
-- KEYS[4]=room:{id}:game
-- ARGV[1]=userId
-- ARGV[2]=username
-- ARGV[3]=roomId
-- ARGV[4]=TTL (s)

-- Codifica uma resposta de erro padronizada em JSON
local function err(code) return cjson.encode({error = code}) end

if redis.call('EXISTS', KEYS[1]) == 0 then
    return err('ROOM_NOT_FOUND')
end

local current = redis.call('GET', KEYS[3])
if current and current ~= ARGV[3]
    and redis.call('HEXISTS', 'room:' .. current .. ':players', ARGV[1]) == 1 then
    return err('ALREADY_IN_ROOM')
end

if redis.call('HEXISTS', KEYS[2], ARGV[1]) == 1 then
    redis.call('SET', KEYS[3], ARGV[3])
    return cjson.encode({ok = true, joined = false, seq = tonumber(redis.call('HGET', KEYS[1], 'seq'))})
end

-- Só não é possível entrar durante uma partida. Uma sala FINISHED continua
-- aberta: ela pode ter várias partidas, e quem entra espera o próximo START.
if redis.call('HGET', KEYS[1], 'status') == 'PLAYING' then
    return err('GAME_IN_PROGRESS')
end

if redis.call('HLEN', KEYS[2]) >= tonumber(redis.call('HGET', KEYS[1], 'maxPlayers')) then
    return err('ROOM_FULL')
end

redis.call('HSET', KEYS[2], ARGV[1], ARGV[2])
redis.call('SET', KEYS[3], ARGV[3])

-- A sala volta a esperar o próximo START: FULL se encheu, WAITING se ainda há vaga
if redis.call('HLEN', KEYS[2]) >= tonumber(redis.call('HGET', KEYS[1], 'maxPlayers')) then
    redis.call('HSET', KEYS[1], 'status', 'FULL')
else
    redis.call('HSET', KEYS[1], 'status', 'WAITING')
end

local seq = redis.call('HINCRBY', KEYS[1], 'seq', 1)

redis.call('EXPIRE', KEYS[1], ARGV[4])
redis.call('EXPIRE', KEYS[2], ARGV[4])
redis.call('EXPIRE', KEYS[4], ARGV[4])

return cjson.encode({ok = true, joined = true, seq = seq})
