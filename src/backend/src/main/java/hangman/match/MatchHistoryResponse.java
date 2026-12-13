/**
 * Registro de uma partida no histórico do usuário autenticado
 * Data última atualização: 11/12/2026
 */

package hangman.match;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Partida finalizada conforme a visão de um usuário autenticado
 *
 * @param myScore  pontuação do usuário autenticado
 * @param myResult resultado do usuário autenticado
 * @param players  todos os participantes, ordenados por pontuação
 */
public record MatchHistoryResponse(
        UUID matchId,
        UUID roomId,
        String roomName,
        String word,
        EndReason endReason,
        Instant startedAt,
        Instant finishedAt,
        int myScore,
        MatchResult myResult,
        List<MatchPlayerResponse> players) {
}
