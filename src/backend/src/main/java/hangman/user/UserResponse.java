/*
 * Dados públicos do usuário enviados ao cliente.
 * Data última atualização: 09/12/2026
 */
package hangman.user;

import java.time.Instant;
import java.util.UUID;

/**
 * Dados públicos de um usuário enviados ao cliente. Não inclui o hash da senha.
 */
public record UserResponse(
        UUID id,
        String username,
        Instant createdAt) {
}
