/**
 * Consultas ao ranking
 * Data última atualização: 11/12/2026
 */

package hangman.ranking;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consulta o ranking global */
@Service
public class RankingService {

    private final UserScoreRepository scores;

    /** Construtor */
    public RankingService(UserScoreRepository scores) {
        this.scores = scores;
    }

    /** Retorna os melhores jogadores no rankinng */
    @Transactional(readOnly = true)
    public List<RankingEntryResponse> topPlayers(int limit) {
        return scores.bestPlayers(limit);
    }
}
