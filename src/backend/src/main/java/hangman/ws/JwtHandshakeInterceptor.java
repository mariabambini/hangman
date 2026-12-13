/**
 * Antes de enviar ao handler do WS, verifica o token.
 * Data última atualização: 11/12/2026
 */
package hangman.ws;

import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;
import org.jspecify.annotations.Nullable;
import hangman.auth.JwtService;
import io.jsonwebtoken.JwtException;

/** Só permite a conexão com um token válido. */
@Component
public class JwtHandshakeInterceptor implements HandshakeInterceptor {

    /** Nome do atributo da sessão onde fica o id do usuário. */
    public static final String USER_ID = "userId";

    private final JwtService service;

    /** Recebe o serviço do Spring (injeção pelo construtor). */
    public JwtHandshakeInterceptor(JwtService service) {
        this.service = service;
    }

    /** Roda antes do handshake (true: aceita a conexão, false: recusa). */
    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
            WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String token = UriComponentsBuilder.fromUri(request.getURI())
                .build()
                .getQueryParams()
                .getFirst("token");
        if (token == null) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }

        try {
            UUID userId = service.extractUserId(token);
            attributes.put(USER_ID, userId);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
    }

    /** Roda depois do handshake. */
    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
            WebSocketHandler wsHandler, @Nullable Exception exception) {

    }
}
