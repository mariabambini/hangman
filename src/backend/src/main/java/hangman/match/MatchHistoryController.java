/**
 * Endpoint HTTP do histórico de partidas
 * Data última atualização: 12/12/2026
 */

package hangman.match;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import hangman.auth.JwtAuthInterceptor;
import hangman.common.PageResponse;

/** Endpoint HTTP do histórico de partidas */
@RestController
@RequestMapping("/api/users/me/matches")
public class MatchHistoryController {

    private final MatchHistoryService historyService;

    /** Construtor */
    public MatchHistoryController(MatchHistoryService historyService) {
        this.historyService = historyService;
    }

    /** Retorna as partidas finalizadas do usuário, da mais recente para a mais antiga */
    @GetMapping
    public PageResponse<MatchHistoryResponse> history(
            @RequestAttribute(JwtAuthInterceptor.USER_ID_ATTRIBUTE) UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return historyService.history(userId, Math.max(page, 0), Math.min(Math.max(size, 1), 100));
    }
}
