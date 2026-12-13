/**
 * Define o resultado final de cada jogador em uma partida
 * Data última atualização: 11/12/2026
 */

package hangman.match;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;

/**
 * Decide o resultado de um jogador (WON, LOST ou DRAW). 
 * Vence quem tem a maior pontuação. 
 * Se mais de um jogador empata, todos eles ficam com DRAW, e os demais ficam com LOST.
 */
@Component
public class ResultCalculator {

    /** Resultado de cada participante */
    public Map<UUID, MatchResult> calculate(List<FinishedMatch.Player> players) {
        int highestScore = players.stream().mapToInt(FinishedMatch.Player::score).max().orElse(0);
        long nPlayersOnTop = players.stream().filter(p -> p.score() == highestScore).count();

        Map<UUID, MatchResult> results = new HashMap<>();
        for (FinishedMatch.Player player : players) {
            MatchResult result;

            if (player.score() != highestScore) {
                result = MatchResult.LOST;
            } else {
                result = nPlayersOnTop == 1 ? MatchResult.WON : MatchResult.DRAW;
            }
            
            results.put(player.userId(), result);
        }
        
        return results;
    }
}
