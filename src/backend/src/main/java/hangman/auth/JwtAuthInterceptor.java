/*
 * Valida o token JWT antes das rotas protegidas.
 * Data última atualização: 09/12/2026
 */
package hangman.auth;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Executa antes dos controllers das rotas protegidas.
 */
@Component
public class JwtAuthInterceptor implements HandlerInterceptor {

    /** Nome do atributo da requisição onde fica o id do usuário autenticado. */
    public static final String USER_ID_ATTRIBUTE = "userId";

    private final JwtService jwtService;

    /**
     * Recebe o JwtService do Spring (injeção pelo construtor).
     */
    public JwtAuthInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    /**
     * Roda antes do controller. Retorna {@code true} para deixar a requisição
     * seguir; se o token estiver ausente ou inválido, lança
     * {@link AuthExceptions.InvalidToken} (convertida em 401 pelo ApiExceptionHandler).
     */
    @Override
    public boolean preHandle(HttpServletRequest request,
            HttpServletResponse response,
            Object handler) {
        // O navegador envia um OPTIONS (preflight de CORS) sem token antes das
        // chamadas do frontend; ele precisa passar.
        if ("OPTIONS".equals(request.getMethod())) {
            return true;
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new AuthExceptions.InvalidToken();
        }

        String token = header.substring("Bearer ".length());
        try {
            UUID userId = jwtService.extractUserId(token);
            request.setAttribute(USER_ID_ATTRIBUTE, userId);
        } catch (JwtException | IllegalArgumentException e) {
            // JwtException: assinatura falsa, token vencido ou malformado.
            // IllegalArgumentException: subject que não é um UUID válido.
            throw new AuthExceptions.InvalidToken();
        }
        return true;
    }
}
