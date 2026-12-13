/**
 * Registra o endpoint WebSocket do jogo.
 * Data última atualização: 11/12/2026
 */
package hangman.ws;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * Configuração do WebSocket: liga o endereço /ws ao handler do jogo e exige
 * um token válido antes de aceitar a conexão.
 */
@Configuration
@EnableWebSocket
public class WSConfig implements WebSocketConfigurer {

    private final GameWSHandler handler;
    private final JwtHandshakeInterceptor interceptor;

    /** Recebe o handler e o interceptor do Spring */
    public WSConfig(GameWSHandler handler, JwtHandshakeInterceptor interceptor) {
        this.handler = handler;
        this.interceptor = interceptor;
    }

    /**
     * Registra o endpoint /ws: o interceptor valida o token antes do handshake
     * e o handler trata a conexão depois de aceita. Aceita só origens
     * localhost (nginx e Vite).
     */
    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/ws")
                .addInterceptors(interceptor)
                .setAllowedOriginPatterns("http://localhost:*");
    }
}
