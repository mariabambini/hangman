/**
 * Conteúdo da mensagem GAME_FINISHED enviada pelo servidor.
 * Data última atualização: 11/12/2026
 */
package hangman.ws;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import hangman.redis.RoomSnapshot;

/**
 * Fim de uma partida, enviado a todos os jogadores da sala.
 *
 * @param matchId   partida que terminou
 * @param word      palavra revelada
 * @param endReason WORD_GUESSED (alguém completou a palavra) ou ALL_ELIMINATED
 *                  (ninguém mais tem vidas)
 * @param winnerId  jogador com a maior pontuação (null em caso de empate)
 * @param scores    pontuação final de cada jogador, inclusive de quem saiu
 * @param seq       número do evento
 */
public record GameFinishedPayload(
        String matchId,
        String word,
        String endReason,
        UUID winnerId,
        List<Score> scores,
        long seq) {

    /**
     * Pontuação final de um jogador.
     *
     * @param left se o jogador saiu da sala antes do fim (os pontos são mantidos)
     */
    public record Score(UUID playerId, String username, int score, boolean left) {
    }

    /**
     * Monta o conteúdo a partir do snapshot lido depois do fim da partida
     * (quando o snapshot já revela a palavra).
     */
    public static GameFinishedPayload from(RoomSnapshot snapshot, String endReason, long seq) {
        RoomStatePayload.Game game = RoomStatePayload.from(snapshot).game();
        List<RoomStatePayload.GamePlayer> players = game == null ? List.of() : game.players();

        List<Score> scores = players.stream()
                .map(p -> new Score(p.id(), p.username(), p.score(), p.left()))
                .sorted(Comparator.comparingInt(Score::score).reversed())
                .toList();

        return new GameFinishedPayload(
                game == null ? null : game.matchId(),
                snapshot.word(),
                endReason,
                winner(scores),
                scores,
                seq);
    }

    /** Jogador com a maior pontuação; null se não houver jogadores ou se houver empate no topo. */
    private static UUID winner(List<Score> sortedScores) {
        if (sortedScores.isEmpty()) {
            return null;
        }
        if (sortedScores.size() > 1 && sortedScores.get(0).score() == sortedScores.get(1).score()) {
            return null;
        }
        return sortedScores.get(0).playerId();
    }
}
