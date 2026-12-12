/**
 * Acesso ao estado das salas no Redis através dos scripts Lua.
 * Data última atualização: 11/12/2026
 */
package hangman.redis;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import hangman.room.Room;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Lê e altera o estado das salas no Redis através dos scripts Lua. */
@Component
public class RoomStore {

    private final StringRedisTemplate redis;
    private final RedisScripts scripts;
    private final JsonMapper json;

    /** Tempo, em segundos, até as chaves de uma sala sem atividade expirarem. */
    private final String roomTtlSeconds;

    /** Pontos por ocorrência de letra acertada. */
    private final String pointsPerLetter;

    /** Bônus para quem completa a palavra. */
    private final String completionBonus;

    /** Vidas disponíveis para cada jogador no início da partida. */
    private final String initialLives;

    /** Recebe o template do Redis, os scripts, o conversor de JSON e as regras de pontuação. */
    public RoomStore(StringRedisTemplate redis, RedisScripts scripts, JsonMapper json,
            @Value("${hangman.redis.room-ttl}") Duration roomTtl,
            @Value("${hangman.game.points-per-letter}") int pointsPerLetter,
            @Value("${hangman.game.completion-bonus}") int completionBonus,
            @Value("${hangman.game.initial-lives:6}") int initialLives) {
        this.redis = redis;
        this.scripts = scripts;
        this.json = json;
        this.roomTtlSeconds = String.valueOf(roomTtl.toSeconds());
        this.pointsPerLetter = String.valueOf(pointsPerLetter);
        this.completionBonus = String.valueOf(completionBonus);
        this.initialLives = String.valueOf(initialLives);
    }

    /**
     * Inicia uma partida no Redis de forma atômica.
     *
     * @throws ScriptErrorException com ROOM_NOT_FOUND, NOT_IN_ROOM,
     *         NOT_ROOM_CREATOR, GAME_IN_PROGRESS ou NOT_ENOUGH_PLAYERS
     */
    public String start(UUID roomId, UUID userId, String word) {
        String matchId = UUID.randomUUID().toString();
        run(scripts.start,
                List.of(RedisKeys.room(roomId), RedisKeys.players(roomId),
                        RedisKeys.match(roomId, matchId), RedisKeys.matches(roomId)),
                userId.toString(), matchId, word, Instant.now().toString(), initialLives,
                String.valueOf(Room.MIN_MAX_PLAYERS), roomTtlSeconds);
        return matchId;
    }

    /**
     * Lê o estado da sala sem revelar a palavra de uma partida em andamento.
     *
     * @throws ScriptErrorException com ROOM_NOT_FOUND se a sala não existir
     */
    public RoomSnapshot snapshot(UUID roomId) {
        return snapshot(roomId, null);
    }

    /** Lê uma partida específica, mesmo que outra já tenha sido iniciada na sala. */
    public RoomSnapshot snapshot(UUID roomId, String matchId) {
        JsonNode result = matchId == null
                ? run(scripts.snapshot, List.of(RedisKeys.room(roomId), RedisKeys.players(roomId)))
                : run(scripts.snapshot, List.of(RedisKeys.room(roomId), RedisKeys.players(roomId)), matchId);

        return new RoomSnapshot(
                toMap(result.get("room")),
                toMap(result.get("players")),
                toMap(result.get("game")),
                text(result, "wordState"),
                text(result, "wrongLetters"),
                text(result, "word"));
    }

    /**
     * Processa a tentativa de uma letra, de forma atômica no Redis: duas
     * tentativas ao mesmo tempo são aplicadas uma depois da outra.
     *
     * @param letter uma letra de A a Z, já validada e em maiúscula
     * @throws ScriptErrorException com ROOM_NOT_FOUND, NOT_IN_ROOM,
     *         GAME_NOT_IN_PROGRESS, PLAYER_ELIMINATED ou LETTER_ALREADY_GUESSED
     */
    public GuessResult guess(UUID roomId, UUID userId, String letter) {
        String matchId = currentMatchId(roomId);
        JsonNode result = run(scripts.guess,
                List.of(RedisKeys.room(roomId), RedisKeys.players(roomId), RedisKeys.match(roomId, matchId)),
                userId.toString(), letter, pointsPerLetter, completionBonus, roomTtlSeconds,
                Instant.now().toString(), matchId);

        return new GuessResult(
                result.get("correct").asBoolean(),
                result.get("letter").asString(),
                result.get("wordState").asString(),
                result.get("guessed").asString(),
                result.get("score").asInt(),
                result.get("lives").asInt(),
                result.get("eliminated").asBoolean(),
                result.get("seq").asLong(),
                result.path("finished").asBoolean(false),
                text(result, "endReason"),
                longOrNull(result, "finishedSeq"),
                matchId);
    }

    /**
     * Tira o jogador da sala. Se ele era o criador, outro jogador assume; se
     * havia partida, ele é eliminado dela (os pontos são mantidos). Uma sala
     * vazia com partida recém-finalizada permanece até o evento final ser lido.
     *
     * @throws ScriptErrorException com ROOM_NOT_FOUND ou NOT_IN_ROOM
     */
    public LeaveResult leave(UUID roomId, UUID userId) {
        String matchId = currentMatchIdOrNone(roomId);
        JsonNode result = run(scripts.leave,
                List.of(RedisKeys.room(roomId), RedisKeys.players(roomId), RedisKeys.userRoom(userId),
                        RedisKeys.ROOMS_INDEX, RedisKeys.match(roomId, matchId)),
                userId.toString(), roomId.toString(), roomTtlSeconds, Instant.now().toString(), matchId);

        String creatorId = text(result, "creatorId");

        return new LeaveResult(
                result.get("username").asString(),
                result.path("roomEmpty").asBoolean(false),
                creatorId == null ? null : UUID.fromString(creatorId),
                longOrNull(result, "seq"),
                result.path("finished").asBoolean(false),
                text(result, "endReason"),
                longOrNull(result, "finishedSeq"),
                text(result, "matchId"));
    }

    /** Lê a identificação da partida mais recente, inclusive quando já terminou. */
    private String currentMatchId(UUID roomId) {
        if (!Boolean.TRUE.equals(redis.hasKey(RedisKeys.room(roomId)))) {
            throw new ScriptErrorException("ROOM_NOT_FOUND");
        }
        String matchId = currentMatchIdOrNone(roomId);
        if ("none".equals(matchId)) {
            throw new ScriptErrorException("GAME_NOT_IN_PROGRESS");
        }
        return matchId;
    }

    /** Usa uma chave sentinela quando a sala ainda não tem nenhuma partida. */
    private String currentMatchIdOrNone(UUID roomId) {
        Object value = redis.opsForHash().get(RedisKeys.room(roomId), "currentMatchId");
        return value == null ? "none" : value.toString();
    }

    /**
     * Roda um script, lê o JSON devolvido e transforma {"error": ...} em
     * exceção. Serve para todos os scripts, que respondem {"ok": ...} ou
     * {"error": ...}. Os argumentos são String porque é assim que o
     * StringRedisTemplate os envia ao Redis.
     */
    private JsonNode run(RedisScript<String> script, List<String> keys, String... args) {
        String raw = redis.execute(script, keys, (Object[]) args);
        JsonNode result = json.readTree(raw);

        if (result.has("error")) {
            throw new ScriptErrorException(result.get("error").asString());
        }
        return result;
    }

    /** Converte a lista do HGETALL [campo, valor, campo, valor...] num Map (vazio se ausente). */
    private static Map<String, String> toMap(JsonNode flat) {
        Map<String, String> map = new LinkedHashMap<>();
        if (flat == null) {
            return map;
        }
        for (int i = 0; i + 1 < flat.size(); i += 2) {
            map.put(flat.get(i).asString(), flat.get(i + 1).asString());
        }
        return map;
    }

    /**
     * Lê um campo de texto do resultado (null se ausente). Campos que o Lua
     * deixa como nil não aparecem no JSON.
     */
    private static String text(JsonNode result, String field) {
        return result.has(field) ? result.get(field).asString() : null;
    }

    /** Lê um campo numérico do resultado (null se ausente). */
    private static Long longOrNull(JsonNode result, String field) {
        return result.has(field) ? result.get(field).asLong() : null;
    }
}
