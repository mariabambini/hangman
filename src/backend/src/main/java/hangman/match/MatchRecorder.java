/**
 * Conversão de um snapshot do Redis em uma FinishedMatch
 * Data última atualização: 12/12/2026
 */


package hangman.match;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import hangman.redis.RoomSnapshot;

/**
 * Converte o snapshot de uma partida terminada em FinishedMatch e persiste-a
 */
@Component
public class MatchRecorder {

    private static final Logger log = LoggerFactory.getLogger(MatchRecorder.class);

    private final MatchPersistence persistence;

    /** Construtor */
    public MatchRecorder(MatchPersistence persistence) {
        this.persistence = persistence;
    }

    /** Registra a partida terminada da sala */
    public void record(UUID roomId, RoomSnapshot snapshot) {
        try {
            persistence.saveFinished(toFinishedMatch(roomId, snapshot));
        } catch (RuntimeException e) {
            log.error("Não foi possível gravar a partida da sala {} no PostgreSQL", roomId, e);
        }
    }

    /**
     * Lê um snapshot e converte para FinishedMatch
     */
    static FinishedMatch toFinishedMatch(UUID roomId, RoomSnapshot snapshot) {
        Map<String, String> room = snapshot.room();
        Map<String, String> game = snapshot.game();
        
        List<FinishedMatch.Player> players = new ArrayList<>();

        for (Map.Entry<String, String> field : game.entrySet()) {
            if (field.getKey().startsWith("name:")) {
                String id = field.getKey().substring("name:".length());

                players.add(new FinishedMatch.Player(
                        UUID.fromString(id),
                        field.getValue(),
                        Integer.parseInt(game.getOrDefault("score:" + id, "0")),
                        Integer.parseInt(game.getOrDefault("lives:" + id, "0"))));
            }
        }

        Instant startedAt = Instant.parse(game.get("startedAt"));
        Instant finishedAt = Instant.parse(game.get("finishedAt"));

        if (finishedAt.isBefore(startedAt)) {
            finishedAt = startedAt;
        }

        return new FinishedMatch(
                UUID.fromString(game.get("matchId")), roomId,
                room.get("name"), UUID.fromString(room.get("creatorId")),
                Instant.parse(room.get("createdAt")),
                snapshot.word(), EndReason.valueOf(game.get("endReason")),
                UUID.fromString(game.get("startedBy")), startedAt, finishedAt, players);
    }
}
