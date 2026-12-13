/*
 * Publisher de eventos de sala via Redis Pub/Sub
 * Data última atualização: 10/12/2026
 */

package hangman.redis;

import java.util.UUID;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

/** Publicador de mensagens de eventos no canal Pub/Sub do Redis */
@Component
public class RoomEventPublisher {

    private final StringRedisTemplate redis;
    private final JsonMapper json;

    /** Cria o publicador com o template Redis e o serializador JSON */
    public RoomEventPublisher(StringRedisTemplate redis, JsonMapper json) {
        this.redis = redis;
        this.json = json;
    }

    /** Serializa a mensagem em JSON e publica no canal Pub/Sub da sala informada */
    public void publish(UUID roomId, Object message) {
        String chanel = RedisKeys.events(roomId);
        String payload = json.writeValueAsString(message);
        redis.convertAndSend(chanel, payload);
    }
}
