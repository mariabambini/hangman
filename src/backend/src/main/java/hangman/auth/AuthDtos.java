/*
 * DTOs das rotas de autenticação: corpos de requisição e resposta.
 * Data última atualização: 10/12/2026
 */
package hangman.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * Agrupa os DTOs de autenticação.
 */
public final class AuthDtos {

    private AuthDtos() {
    }

    /**
     * Corpo da requisição de login.
     */
    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password) {
    }

    /**
     * Corpo da requisição de cadastro, com validações.
     */
    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 50) String username,
            @NotBlank @Size(min = 6, max = 72) String password) {
    }

    /**
     * Resposta de cadastro e login: token, id e username.
     */
    public record AuthResponse(
            String token,
            UUID userId,
            String username) {
    }
}
