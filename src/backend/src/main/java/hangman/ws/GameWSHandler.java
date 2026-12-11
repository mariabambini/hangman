/**
 * Recebe as conexões WebSocket dos jogadores.
 * Criado em: 11/12/2026
 */
package hangman.ws;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/**
 * Trata as conexões WebSocket dos jogadores.
 */
@Component
public class GameWSHandler extends TextWebSocketHandler {
    /**
     * Chamado quando um jogador conecta.
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        UUID userId = (UUID) session.getAttributes().get(JwtHandshakeInterceptor.USER_ID);
        session.sendMessage(new TextMessage("Jogador conectado: "+ userId));
    }
}