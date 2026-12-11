/**
 * Acesso ao estado das salas no Redis através dos scripts Lua.
 * Criado em: 11/12/2026
 */
package hangman.redis;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Lê e altera o estado das salas no Redis através dos scripts Lua. */
@Component
public class RoomStore {

    private final StringRedisTemplate redis;
    private final RedisScripts scripts;
    private final JsonMapper json;

    /** Recebe o template do Redis, os scripts e o conversor de JSON do Spring. */
    public RoomStore(StringRedisTemplate redis, RedisScripts scripts, JsonMapper json) {
        this.redis = redis;
        this.scripts = scripts;
        this.json = json;
    }

    /**
     * Lê o estado da sala sem revelar a palavra de uma partida em andamento.
     *
     * @throws ScriptErrorException com ROOM_NOT_FOUND se a sala não existir
     */
    public RoomSnapshot snapshot(UUID roomId) {
        JsonNode result = run(scripts.snapshot,
                List.of(RedisKeys.room(roomId), RedisKeys.players(roomId), RedisKeys.game(roomId)));

        return new RoomSnapshot(
                toMap(result.get("room")),
                toMap(result.get("players")),
                toMap(result.get("game")),
                text(result, "wordState"),
                text(result, "wrongLetters"),
                text(result, "word"));
    }

    /**
     * Roda um script, lê o JSON devolvido e transforma {"error": ...} em
     * exceção. Serve para todos os scripts, que respondem {"ok": ...} ou
     * {"error": ...}.
     */
    private JsonNode run(RedisScript<String> script, List<String> keys, Object... args) {
        String raw = redis.execute(script, keys, args);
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

    /** Lê um campo de texto do resultado (null se ausente). */
    private static String text(JsonNode result, String field) {
        return result.has(field) ? result.get(field).asString() : null;
    }
}
