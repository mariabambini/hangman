-- Script para sair de uma sala e definir novo líder se necessário
-- Data última atualização: 11/12/2026

-- KEYS[1]=room:{id}
-- KEYS[2]=room:{id}:players
-- KEYS[3]=user:{userId}:room
-- KEYS[4]=rooms:index
-- KEYS[5]=room:{id}:match:{currentMatchId}
-- ARGV[1]=userId
-- ARGV[2]=roomId
-- ARGV[3]=TTL (s)
-- ARGV[4]=agora
-- ARGV[5]=currentMatchId

-- Codifica uma resposta de erro padronizada em JSON
local function err(code) return cjson.encode({error = code}) end

if redis.call('EXISTS', KEYS[1]) == 0 then
    return err('ROOM_NOT_FOUND')
end

local username = redis.call('HGET', KEYS[2], ARGV[1])

if not username then
    return err('NOT_IN_ROOM')
end

if redis.call('HGET', KEYS[1], 'status') == 'PLAYING' and ARGV[5]
        and redis.call('HGET', KEYS[1], 'currentMatchId') ~= ARGV[5] then
    return err('GAME_NOT_IN_PROGRESS')
end

redis.call('HDEL', KEYS[2], ARGV[1])
redis.call('DEL', KEYS[3])

if redis.call('HGET', KEYS[1], 'status') == 'FULL' then
    redis.call('HSET', KEYS[1], 'status', 'WAITING')
end

-- Se houver uma partida em andamento, o jogador é removido e a partida pode acabar
local finished, endReason = false, nil

if redis.call('HGET', KEYS[1], 'status') == 'PLAYING'
        and redis.call('HEXISTS', KEYS[5], 'lives:' .. ARGV[1]) == 1 then
    redis.call('HSET', KEYS[5], 'lives:' .. ARGV[1], 0, 'left:' .. ARGV[1], 1)

    local fields = redis.call('HGETALL', KEYS[5])
    local active = false

    for i = 1, #fields, 2 do
        if string.sub(fields[i], 1, 6) == 'lives:' and tonumber(fields[i + 1]) > 0 then
            active = true
            break
        end
    end

    if not active then finished, endReason = true, 'ALL_ELIMINATED' end
end

local roomEmpty = redis.call('HLEN', KEYS[2]) == 0
if roomEmpty then
    redis.call('ZREM', KEYS[4], ARGV[2])
end

-- Se o criador saiu, define um novo criador em um sorteio
local creatorId = redis.call('HGET', KEYS[1], 'creatorId')

if not roomEmpty and creatorId == ARGV[1] then
    creatorId = redis.call('HRANDFIELD', KEYS[2])
    redis.call('HSET', KEYS[1], 'creatorId', creatorId)
end

local seq = redis.call('HINCRBY', KEYS[1], 'seq', 1)
local finishedSeq = nil

if finished then
    redis.call('HSET', KEYS[1], 'status', 'FINISHED')
    redis.call('HSET', KEYS[5], 'endReason', endReason, 'finishedAt', ARGV[4])
    finishedSeq = redis.call('HINCRBY', KEYS[1], 'seq', 1)
end

-- Mantém uma sala finalizada por tempo suficiente para que GAME_FINISHED leia seu final.
    if redis.call('HGET', KEYS[1], 'status') ~= 'FINISHED' then
        redis.call('DEL', KEYS[1], KEYS[2])
        return cjson.encode({ok = true, username = username, roomEmpty = true})
    end
    redis.call('EXPIRE', KEYS[1], ARGV[3])
    redis.call('EXPIRE', KEYS[2], ARGV[3])
    redis.call('EXPIRE', KEYS[5], ARGV[3])
    return cjson.encode({ok = true, username = username, roomEmpty = true,
        matchId = ARGV[5], finished = finished, endReason = endReason, finishedSeq = finishedSeq})
end

redis.call('EXPIRE', KEYS[1], ARGV[3])
redis.call('EXPIRE', KEYS[2], ARGV[3])
redis.call('EXPIRE', KEYS[5], ARGV[3])

return cjson.encode({ok = true, username = username, creatorId = creatorId, seq = seq,
    matchId = ARGV[5], finished = finished, endReason = endReason, finishedSeq = finishedSeq})
