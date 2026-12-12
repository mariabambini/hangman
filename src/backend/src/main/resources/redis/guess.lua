-- Script para processar uma tentativa de um jogador
-- Data última atualização: 11/12/2026

-- KEYS[1]=room:{id}
-- KEYS[2]=room:{id}:players
-- KEYS[3]=room:{id}:match:{matchId}
-- ARGV[1]=userId
-- ARGV[2]=letra
-- ARGV[3]=pontos por letra
-- ARGV[4]=pontos por conclusão
-- ARGV[5]=TTL (s)
-- ARGV[6]=agora
-- ARGV[7]=matchId esperado

-- Codifica uma resposta de erro padronizada em JSON 
local function err(code) return cjson.encode({error = code}) end

if redis.call('EXISTS', KEYS[1]) == 0 then return err('ROOM_NOT_FOUND') end
if redis.call('HEXISTS', KEYS[2], ARGV[1]) == 0 then return err('NOT_IN_ROOM') end
if redis.call('HGET', KEYS[1], 'status') ~= 'PLAYING' then return err('GAME_NOT_IN_PROGRESS') end
if ARGV[7] and redis.call('HGET', KEYS[1], 'currentMatchId') ~= ARGV[7] then return err('GAME_NOT_IN_PROGRESS') end

local livesField = 'lives:' .. ARGV[1]
local scoreField = 'score:' .. ARGV[1]
local lives = tonumber(redis.call('HGET', KEYS[3], livesField))

if lives == nil or lives <= 0 then return err('PLAYER_ELIMINATED') end

local word = redis.call('HGET', KEYS[3], 'word')
local guessed = redis.call('HGET', KEYS[3], 'guessed')

if string.find(guessed, ARGV[2], 1, true) then return err('LETTER_ALREADY_GUESSED') end
guessed = guessed .. ARGV[2]

local count = 0
for i = 1, #word do
    if string.sub(word, i, i) == ARGV[2] then count = count + 1 end
end

local correct = count > 0
local score = tonumber(redis.call('HGET', KEYS[3], scoreField))

if correct then
    score = score + count * tonumber(ARGV[3])
else
    lives = lives - 1
end

-- Estado da palavra e verificação de conclusão
local state, complete = {}, true

for i = 1, #word do
    local ch = string.sub(word, i, i)

    if string.find(guessed, ch, 1, true) then
        state[i] = ch
    else
        state[i] = '_'
        complete = false
    end
end

state = table.concat(state)

if complete then score = score + tonumber(ARGV[4]) end

redis.call('HSET', KEYS[3], 'guessed', guessed, 'wordState', state, scoreField, score, livesField, lives)

-- Palavra completa ou acabaram as vidas de todos os jogadores
local finished, endReason = false, nil

if complete then
    finished, endReason = true, 'WORD_GUESSED'
else
    local fields = redis.call('HGETALL', KEYS[3])
    local active = false

    for i = 1, #fields, 2 do
        if string.sub(fields[i], 1, 6) == 'lives:' and tonumber(fields[i + 1]) > 0 then
            active = true
            break
        end
    end

    if not active then finished, endReason = true, 'ALL_ELIMINATED' end
end

local seq = redis.call('HINCRBY', KEYS[1], 'seq', 1)
local finishedSeq = nil

if finished then
    redis.call('HSET', KEYS[1], 'status', 'FINISHED')
    redis.call('HSET', KEYS[3], 'endReason', endReason, 'finishedAt', ARGV[6])
    finishedSeq = redis.call('HINCRBY', KEYS[1], 'seq', 1)
end

for i = 1, 3 do redis.call('EXPIRE', KEYS[i], ARGV[5]) end

return cjson.encode({ok = true, correct = correct, letter = ARGV[2], wordState = state,
    guessed = guessed, score = score, lives = lives, eliminated = (lives <= 0), seq = seq,
    finished = finished, endReason = endReason, finishedSeq = finishedSeq})
