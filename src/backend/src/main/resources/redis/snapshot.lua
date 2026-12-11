-- Script para gerar um snapshot do estado da sala de uma sala
-- Criado em: 10/12/2026

 -- KEYS[1]=room:{id}
 -- KEYS[2]=room:{id}:players
 -- KEYS[3]=room:{id}:game

if redis.call('EXISTS', KEYS[1]) == 0 then return cjson.encode({error = 'ROOM_NOT_FOUND'}) end

local result = {
    ok = true,
    room = redis.call('HGETALL', KEYS[1]),
    players = redis.call('HGETALL', KEYS[2])
}

if redis.call('EXISTS', KEYS[3]) == 1 then
    local fields = redis.call('HGETALL', KEYS[3])
    local word, guessed, game = '', '', {}

    for i = 1, #fields, 2 do
        if fields[i] == 'word' then
            word = fields[i + 1]
        else
            game[#game + 1] = fields[i]
            game[#game + 1] = fields[i + 1]

            if fields[i] == 'guessed' then guessed = fields[i + 1] end
        end
    end

    local state, wrong = {}, {}

    for i = 1, #word do
        local ch = string.sub(word, i, i)
        state[i] = string.find(guessed, ch, 1, true) and ch or '_'
    end

    for i = 1, #guessed do
        local ch = string.sub(guessed, i, i)
        if not string.find(word, ch, 1, true) then wrong[#wrong + 1] = ch end
    end

    result.game = game
    result.wordState = table.concat(state)
    result.wordLength = #word
    result.wrongLetters = table.concat(wrong)

    if redis.call('HGET', KEYS[1], 'status') == 'FINISHED' then result.word = word end
end

return cjson.encode(result)
