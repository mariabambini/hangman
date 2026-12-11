/**
 * Recebe as conexões WebSocket dos jogadores.
 * Criado em: 11/12/2026
 */
package hangman.ws;

import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/**
 * Trata as conexões WebSocket dos jogadores.
 */
@Component
public class GameWSHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(GameWSHandler.class);

    private final SessionRegistry registry;

    /** Recebe o registro do Spring (injeção pelo construtor). */
    public GameWSHandler(SessionRegistry registry) {
        this.registry = registry;
    }

    /** Chamado quando um jogador conecta. */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        UUID userId = (UUID) session.getAttributes().get(JwtHandshakeInterceptor.USER_ID);
        log.info("Usuário {} conectou (sessão {})", userId, session.getId());
        session.sendMessage(new TextMessage("Jogador conectado: " + userId));
    }

    /** Chamado quando a conexão termina. */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        registry.unregister(session);
        UUID userId = (UUID) session.getAttributes().get(JwtHandshakeInterceptor.USER_ID);
        log.info("Usuário {} desconectou (sessão {}): {}", userId, session.getId(), status);
    }
}