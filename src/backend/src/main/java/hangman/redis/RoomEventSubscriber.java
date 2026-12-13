/*
 * Subscriber de eventos de sala via Redis Pub/Sub
 * Data última atualização: 10/12/2026
 */

package hangman.redis;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import hangman.ws.SessionRegistry;

/** Assinante dos canais Pub/Sub de eventos no Redis */
@Component
public class RoomEventSubscriber implements MessageListener {

    private static final Logger log = LoggerFactory.getLogger(RoomEventSubscriber.class);

    private final SessionRegistry registry;

    /** Recebe o registro de sessões do Spring (injeção pelo construtor). */
    public RoomEventSubscriber(SessionRegistry registry) {
        this.registry = registry;
    }

    /** Extrai o identificador da sala do canal recebido e encaminha o payload JSON para processamento */
    @Override
    public void onMessage(Message message, @Nullable byte[] pattern) {
        String channel = new String(message.getChannel(), StandardCharsets.UTF_8);
        
        if (!channel.startsWith(RedisKeys.EVENTS_PREFIX)) {
            log.warn("Mensagem ignorada: canal do Redis inesperado: {}", channel);
            return;
        }

        UUID roomId;

        try {
            roomId = UUID.fromString(channel.substring(RedisKeys.EVENTS_PREFIX.length()));
        } catch (IllegalArgumentException e) {
            log.error("roomId inválido no canal do Redis: {}", channel, e);
            return;
        }

        String payloadJson = new String(message.getBody(), StandardCharsets.UTF_8);
        handleEvent(roomId, payloadJson);
    }

    /**
     * Repassa o evento, sem alterar, a cada conexão desta instância associada à
     * sala. As sessões do registro já são as versões seguras para várias
     * threads. Uma falha numa conexão não impede a entrega às demais.
     */
    protected void handleEvent(UUID roomId, String payloadJson) {
        log.debug("Evento de sala recebido: roomId={} payload={}", roomId, payloadJson);

        TextMessage message = new TextMessage(payloadJson);

        for (WebSocketSession session : registry.sessionsInRoom(roomId)) {
            if (!session.isOpen()) {
                continue;
            }
            try {
                session.sendMessage(message);
            } catch (IOException | IllegalStateException e) {
                log.warn("Falha ao entregar evento de sala à sessão {}: {}", session.getId(), e.getMessage());
            }
        }
    }
}
