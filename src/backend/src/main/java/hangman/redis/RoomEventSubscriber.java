/**
 * Definição de um subscriber de um Room
 * Criado em: 10/12/2026
 */

package hangman.redis;

import java.nio.charset.StandardCharsets;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class RoomEventSubscriber implements MessageListener {

    private static final Logger log = LoggerFactory.getLogger(RoomEventSubscriber.class);

    private final JsonMapper json;

    public RoomEventSubscriber(JsonMapper json) {
        this.json = json;
    }

    @Override
    public void onMessage(Message message, @Nullable byte[] pattern) {
        String raw = new String(message.getBody(), StandardCharsets.UTF_8);
        try {
            RoomEvent event = json.readValue(raw, RoomEvent.class);
            handleEvent(event);
        } catch (Exception e) {
            log.error("Failed to deserialize Redis room event: {}", raw, e);
        }
    }

    protected void handleEvent(RoomEvent event) {
        // TODO: Forward to local WebSocket clients subscribed to /topic/rooms/{roomId}
        log.debug("Received room event: type={} roomId={} seq={}",
                event.type(), event.roomId(), event.seq());
    }
}
