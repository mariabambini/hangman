/*
 * Publisher de eventos de sala via Redis Pub/Sub
 * Criado em: 10/12/2026
 */

package hangman.redis;

import java.util.UUID;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

@Component
public class RoomEventPublisher {

    private final StringRedisTemplate redis;
    private final JsonMapper json;

    public RoomEventPublisher(StringRedisTemplate redis, JsonMapper json) {
        this.redis = redis;
        this.json = json;
    }

    public void publish(UUID roomId, Object message) {
        String chanel = RedisKeys.events(roomId);
        String payload = json.writeValueAsString(message);
        redis.convertAndSend(chanel, payload);
    }
}
