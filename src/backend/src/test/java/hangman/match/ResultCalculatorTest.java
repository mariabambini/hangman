/**
 * Testes para computar resultados de uma partida
 * Data última atualização: 11/12/2026
 */

package hangman.match;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

/** Testes para o cômputo de ranking */
class ResultCalculatorTest {

    private final ResultCalculator calculator = new ResultCalculator();

    /** Helper para instanciar um jogador de uma partida */
    private static FinishedMatch.Player player(UUID id, int score) {
        return new FinishedMatch.Player(id, "u", score, 0);
    }

    /** Garatne que o jogador com a maior pontuação ganhe e o restante perca */
    @Test
    void highestScoreWins_othersLose() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID();
        Map<UUID, MatchResult> r = calculator.calculate(List.of(player(a, 50), player(b, 20), player(c, 0)));
        assertEquals(MatchResult.WON, r.get(a));
        assertEquals(MatchResult.LOST, r.get(b));
        assertEquals(MatchResult.LOST, r.get(c));
    }

    /** Garante the dois ou mais jogadores empatados resultem em DRAW para ambos, e LOST para o restante*/
    @Test
    void tieForTop_isDrawForTheTied_othersLose() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID();
        Map<UUID, MatchResult> r = calculator.calculate(List.of(player(a, 40), player(b, 40), player(c, 10)));
        assertEquals(MatchResult.DRAW, r.get(a));
        assertEquals(MatchResult.DRAW, r.get(b));
        assertEquals(MatchResult.LOST, r.get(c));
    }

    /** Garante que todo jogador com pontuação zerada resulte em DRAW para todos */
    @Test
    void everyoneWithZero_isDraw() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        Map<UUID, MatchResult> r = calculator.calculate(List.of(player(a, 0), player(b, 0)));
        assertEquals(MatchResult.DRAW, r.get(a));
        assertEquals(MatchResult.DRAW, r.get(b));
    }
}
