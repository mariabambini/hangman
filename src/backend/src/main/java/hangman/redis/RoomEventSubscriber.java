/*
 * Subscriber de eventos de sala via Redis Pub/Sub
 * Criado em: 10/12/2026
 */

package hangman.redis;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

/** Assinante dos canais Pub/Sub de eventos no Redis */
@Component
public class RoomEventSubscriber implements MessageListener {

    private static final Logger log = LoggerFactory.getLogger(RoomEventSubscriber.class);

    /** Extrai o identificador da sala do canal recebido e encaminha o payload JSON para processamento */
    @Override
    public void onMessage(Message message, @Nullable byte[] pattern) {
        String channel = new String(message.getChannel(), StandardCharsets.UTF_8);
        
        if (!channel.startsWith(RedisKeys.EVENTS_PREFIX)) {
            log.warn("Ignoring message from unexpected Redis channel: {}", channel);
            return;
        }

        UUID roomId;

        try {
            roomId = UUID.fromString(channel.substring(RedisKeys.EVENTS_PREFIX.length()));
        } catch (IllegalArgumentException e) {
            log.error("Invalid roomId in Redis channel: {}", channel, e);
            return;
        }

        String payloadJson = new String(message.getBody(), StandardCharsets.UTF_8);
        handleEvent(roomId, payloadJson);
    }

    /** Processa o evento JSON recebido e envia-o para a sala informada */
    protected void handleEvent(UUID roomId, String payloadJson) {
        // TODO: look up local WebSocket sessions subscribed to roomId in the session registry and send payloadJson directly to each open session.
        log.debug("Received room event: roomId={} payload={}", roomId, payloadJson);
    }
}
