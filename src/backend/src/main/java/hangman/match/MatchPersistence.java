/**
 * Persistência de uma partida finalizada
 * Data última atualização: 12/12/2026
 */


package hangman.match;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import hangman.ranking.UserScoreRepository;

/** Persiste no PostgreSQL uma partida finalizada, seus participantes e a pontuação acumulada de cada um */
@Service
public class MatchPersistence {

    private final MatchRepository matches;
    private final UserScoreRepository scores;
    private final ResultCalculator calculator;

    public MatchPersistence(MatchRepository matches, UserScoreRepository scores,
            ResultCalculator calculator) {
        this.matches = matches;
        this.scores = scores;
        this.calculator = calculator;
    }

    /**
     * Registra a sala, partida, participantes e soma os pontos em uma transação. 
     * Se a partida já estava gravada, não soma nada de novo e devolve o a partida previamente salva
     *
     * @return o resultado de cada participante, ordenado por pontuação
     */
    @Transactional
    public List<MatchPlayerResponse> saveFinished(FinishedMatch match) {
        matches.insertRoom(match.roomId(), match.roomName(), match.roomCreatedBy(), match.roomCreatedAt());

        if (!matches.insertMatch(match)) {
            return matches.findPlayers(List.of(match.matchId()))
                    .getOrDefault(match.matchId(), List.of());
        }

        Map<UUID, MatchResult> results = calculator.calculate(match.players());

        // Ordem fixa por id para evitar deadlock entre partidas que terminam ao mesmo tempo e atualizam os mesmos usuários
        List<FinishedMatch.Player> ordered = match.players().stream()
                .sorted(Comparator.comparing(FinishedMatch.Player::userId))
                .toList();
        
        for (FinishedMatch.Player player : ordered) {
            MatchResult result = results.get(player.userId());
            matches.insertPlayer(match.matchId(), player.userId(), player.score(), player.livesRemaining(), result);
            scores.addMatch(player.userId(), player.score(), result == MatchResult.WON, match.finishedAt());
        }

        return match.players().stream()
                .map(p -> new MatchPlayerResponse(p.userId(), p.username(), p.score(), p.livesRemaining(), results.get(p.userId())))
                .sorted(Comparator.comparingInt(MatchPlayerResponse::score).reversed().thenComparing(MatchPlayerResponse::username))
                .toList();
    }
}
