/**
 * Endpoints HTTP do ranking
 * Data última atualização: 11/12/2026
 */

package hangman.ranking;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint HTTP do ranking */
@RestController
@RequestMapping("/api/rankings")
public class RankingController {

    private final RankingService rankingService;

    /** Construtor */
    public RankingController(RankingService rankingService) {
        this.rankingService = rankingService;
    }

    /** Retorna os top jogadores, limitados por 'limit' */
    @GetMapping
    public List<RankingEntryResponse> ranking(@RequestParam(defaultValue = "10") int limit) {
        return rankingService.topPlayers(Math.min(Math.max(limit, 1), 100));
    }
}
