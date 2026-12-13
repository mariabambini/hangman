/**
 * Deinificação de uma partida finalizada
 * Data última atualização: 11/12/2026
 */

package hangman.match;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Partida finalizada obtida a partir do snapshot do Redis
 *
 * @param roomCreatedBy criador da sala no momento da finalização
 */
public record FinishedMatch(
        UUID matchId, UUID roomId, String roomName, UUID roomCreatedBy, Instant roomCreatedAt,
        String word, EndReason endReason, UUID startedBy, Instant startedAt, Instant finishedAt,
        List<Player> players) {

    /** Jogador */
    public record Player(UUID userId, String username, int score, int livesRemaining) {
    }
}
