/**
 * Definição de um publisher de um Room
 * Criado em: 10/12/2026
 */

package hangman.redis;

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

    public void publish(RoomEvent event) {
        String chanel = RedisKeys.events(event.roomId());
        String message = json.writeValueAsString(event);

        redis.convertAndSend(chanel, message);
    }
}
