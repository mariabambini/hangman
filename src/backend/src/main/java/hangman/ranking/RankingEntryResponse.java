/**
 * Definição de um registro no ranking global
 * Data última atualização: 11/12/2026
 */

package hangman.ranking;

import java.util.UUID;

/**
 * Registro do ranking global. 
 * Ordenação: totalScore, depois wins, depois username.
 *
 * @param position      posição, começando em 1
 * @param totalScore    pontuação acumulada em todas as partidas finalizadas
 * @param wins          partidas vencidas
 * @param matchesPlayed partidas finalizadas
 */
public record RankingEntryResponse(
        int position,
        UUID userId,
        String username,
        long totalScore,
        int wins,
        int matchesPlayed) {
}
