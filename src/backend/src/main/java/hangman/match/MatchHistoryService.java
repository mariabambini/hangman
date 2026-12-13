/**
 * Consultas do histórico de partidas de um usuário
 * Data última atualização: 12/12/2026
 */

package hangman.match;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import hangman.common.PageResponse;

/** Consulta o histórico de partidas finalizadas de um usuário */
@Service
public class MatchHistoryService {

    private final MatchRepository matches;

    /** Construtor */
    public MatchHistoryService(MatchRepository matches) {
        this.matches = matches;
    }

    /** Retorna uma página do histórico, com todos os participantes de cada partida */
    @Transactional(readOnly = true)
    public PageResponse<MatchHistoryResponse> history(UUID userId, int page, int size) {
        long total = matches.countHistory(userId);
        List<MatchRepository.HistoryRow> rows = matches.findHistory(userId, size, (long) page * size);
        var players = matches.findPlayers(rows.stream().map(MatchRepository.HistoryRow::matchId).toList());

        List<MatchHistoryResponse> items = rows.stream()
                .map(r -> new MatchHistoryResponse(r.matchId(), r.roomId(), r.roomName(), r.word(),
                        r.endReason(), r.startedAt(), r.finishedAt(), r.myScore(), r.myResult(),
                        players.getOrDefault(r.matchId(), List.of())))
                .toList();

        return new PageResponse<>(items, page, size, total, (int) Math.ceil((double) total / size));
    }
}
