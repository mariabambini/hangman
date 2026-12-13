/*
 * Registro para o resultado final de um jogador em uma partida
 * Data última atualização: 11/12/2026
 */

package hangman.match;

import java.util.UUID;

/**
 * Resultado final de um jogador em uma partida
 *
 * @param score          pontos acumulados
 * @param livesRemaining vidas restantes ao fim da partida
 * @param result         WON, LOST ou DRAW
 */
public record MatchPlayerResponse(
        UUID userId,
        String username,
        int score,
        int livesRemaining,
        MatchResult result) {
}
