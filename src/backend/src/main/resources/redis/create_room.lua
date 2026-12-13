-- Script para criar a sala e inserir o criador nela
-- Data última atualização: 10/12/2026

-- KEYS[1]=room:{id}
-- KEYS[2]=room:{id}:players
-- KEYS[3]=user:{userId}:room
-- KEYS[4]=rooms:index
-- ARGV[1]=userId
-- ARGV[2]=username
-- ARGV[3]=roomId
-- ARGV[4]=nome da sala
-- ARGV[5]=maxPlayers
-- ARGV[6]=createdAt
-- ARGV[7]=createdAt (ms)
-- ARGV[8]=TTL (s)

local current = redis.call('GET', KEYS[3])

if current and current ~= ARGV[3]
    and redis.call('HEXISTS', 'room:' .. current .. ':players', ARGV[1]) == 1 then
        return cjson.encode({error = 'ALREADY_IN_ROOM'})
end

redis.call('HSET', KEYS[1],
           'name', ARGV[4],
           'status', 'WAITING',
           'creatorId', ARGV[1],
           'maxPlayers', ARGV[5],
           'createdAt', ARGV[6],
           'seq', 0)
redis.call('HSET', KEYS[2], ARGV[1], ARGV[2])
redis.call('SET', KEYS[3], ARGV[3])
redis.call('ZADD', KEYS[4], ARGV[7], ARGV[3])
redis.call('EXPIRE', KEYS[1], ARGV[8])
redis.call('EXPIRE', KEYS[2], ARGV[8])

return cjson.encode({ok = true})
