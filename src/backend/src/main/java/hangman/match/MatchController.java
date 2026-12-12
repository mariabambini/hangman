/*
 * Disponibiliza os endpoints HTTP de início e gerenciamento de partidas.
 * Data última atualização: 11/12/2026
 */

package hangman.match;

import java.util.UUID;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import hangman.auth.JwtAuthInterceptor;

/** Recebe as requisições de partidas e delega as regras ao serviço do domínio. */
@RestController
@RequestMapping("/api/rooms/{roomId}")
public class MatchController {
    private final MatchService matchService;

    /** Recebe o serviço responsável pelo ciclo de vida das partidas. */
    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    /** Inicia uma nova partida na sala indicada. */
    @PostMapping("/start")
    public MatchResponse start(
            @PathVariable UUID roomId,
            @RequestAttribute(JwtAuthInterceptor.USER_ID_ATTRIBUTE) UUID userId) {
        return matchService.start(roomId, userId);
    }
}
