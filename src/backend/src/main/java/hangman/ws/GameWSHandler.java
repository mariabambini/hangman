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
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/**
 * Trata as conexões WebSocket dos jogadores.
 */
@Component
public class GameWSHandler extends TextWebSocketHandler {

    /** Nome do atributo da sessão onde fica a versão segura para várias threads. */
    public static final String SAFE_SESSION = "safeSession";

    /** Tempo máximo (ms) de um envio; se passar disso, a conexão é fechada. */
    private static final int SEND_TIME_LIMIT_MS = 5_000;

    /** Tamanho máximo (bytes) da fila de mensagens à espera de envio. */
    private static final int BUFFER_SIZE_LIMIT = 64 * 1024;

    private static final Logger log = LoggerFactory.getLogger(GameWSHandler.class);

    private final SessionRegistry registry;

    /** Recebe o registro do Spring (injeção pelo construtor). */
    public GameWSHandler(SessionRegistry registry) {
        this.registry = registry;
    }

    /**
     * Chamado quando um jogador conecta. Cria a versão da sessão que organiza
     * envios de várias threads e a guarda nos atributos, para que todo envio
     * passe por ela.
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        WebSocketSession safe = new ConcurrentWebSocketSessionDecorator(
                session, SEND_TIME_LIMIT_MS, BUFFER_SIZE_LIMIT);
        session.getAttributes().put(SAFE_SESSION, safe);

        UUID userId = (UUID) session.getAttributes().get(JwtHandshakeInterceptor.USER_ID);
        log.info("Usuário {} conectou (sessão {})", userId, session.getId());
        safe(session).sendMessage(new TextMessage("Jogador conectado: " + userId));
    }

    /** Chamado quando a conexão termina. */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        registry.unregister(session);
        UUID userId = (UUID) session.getAttributes().get(JwtHandshakeInterceptor.USER_ID);
        log.info("Usuário {} desconectou (sessão {}): {}", userId, session.getId(), status);
    }

    /**
     * Devolve a versão da sessão que pode receber envios de várias threads ao
     * mesmo tempo. Todo envio para o jogador deve usar esta versão.
     */
    static WebSocketSession safe(WebSocketSession session) {
        return (WebSocketSession) session.getAttributes().get(SAFE_SESSION);
    }
}