/*
 * Repository para acessar partidas no banco de dados
 * Data última atualização: 12/12/2026
 */

package hangman.match;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL das tabelas rooms, matches e match_players */
@Repository
public class MatchRepository {

    /** Registro do histórico do usuário consultado */
    public record HistoryRow(UUID matchId, UUID roomId, String roomName, String word,
            EndReason endReason, Instant startedAt, Instant finishedAt,
            int myScore, MatchResult myResult) {
    }

    private final JdbcClient jdbc;

    /** Construtor */
    public MatchRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Helper para computa o tempo em UTC a partir de uma instância de Instant */
    private static OffsetDateTime utc(Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    /** Helper para retornar um Instant a partir da tupla retornada  */
    private static Instant instant(ResultSet rs, String column) throws SQLException {
        return rs.getObject(column, OffsetDateTime.class).toInstant();
    }

    /** Registra a sala se ainda não existir */
    public void insertRoom(UUID id, String name, UUID createdBy, Instant createdAt) {
        jdbc.sql("""
                INSERT INTO rooms (id, name, created_by, created_at)
                VALUES (:id, :name, :createdBy, :createdAt)
                ON CONFLICT (id) DO NOTHING
                """)
                .param("id", id)
                .param("name", name)
                .param("createdBy", createdBy)
                .param("createdAt", utc(createdAt))
                .update();
    }

    /** Persiste a partida e retorna true. Retorna false se ela já estava gravada */
    public boolean insertMatch(FinishedMatch match) {
        int rows = jdbc.sql("""
                INSERT INTO matches (id, room_id, word, end_reason, started_by, started_at, finished_at)
                VALUES (:id, :roomId, :word, :endReason, :startedBy, :startedAt, :finishedAt)
                ON CONFLICT (id) DO NOTHING
                """)
                .param("id", match.matchId())
                .param("roomId", match.roomId())
                .param("word", match.word())
                .param("endReason", match.endReason().name())
                .param("startedBy", match.startedBy())
                .param("startedAt", utc(match.startedAt()))
                .param("finishedAt", utc(match.finishedAt()))
                .update();
        return rows == 1;
    }

    /** Persiste a participação de um jogador na partida */
    public void insertPlayer(UUID matchId, UUID userId, int score, int livesRemaining, MatchResult result) {
        jdbc.sql("""
                INSERT INTO match_players (match_id, user_id, score, lives_remaining, result)
                VALUES (:matchId, :userId, :score, :lives, :result)
                ON CONFLICT (match_id, user_id) DO NOTHING
                """)
                .param("matchId", matchId)
                .param("userId", userId)
                .param("score", score)
                .param("lives", livesRemaining)
                .param("result", result.name())
                .update();
    }

    /** Participantes de cada partida, ordenados por pontuação */
    public Map<UUID, List<MatchPlayerResponse>> findPlayers(Collection<UUID> matchIds) {
        Map<UUID, List<MatchPlayerResponse>> playersByMatch = new HashMap<>();
        
        if (matchIds.isEmpty()) {
            return playersByMatch;
        }

        jdbc.sql("""
                SELECT mp.match_id, mp.user_id, u.username, mp.score, mp.lives_remaining, mp.result
                FROM match_players mp
                JOIN users u ON u.id = mp.user_id
                WHERE mp.match_id IN (:ids)
                ORDER BY mp.score DESC, u.username ASC
                """)
                .param("ids", matchIds)
                .query(rs -> {
                    playersByMatch.computeIfAbsent(rs.getObject("match_id", UUID.class), k -> new ArrayList<>())
                            .add(new MatchPlayerResponse(
                                    rs.getObject("user_id", UUID.class),
                                    rs.getString("username"),
                                    rs.getInt("score"),
                                    rs.getInt("lives_remaining"),
                                    MatchResult.valueOf(rs.getString("result"))));
                });
                
        return playersByMatch;
    }

    /** Partidas finalizadas do usuário, da mais recente para a mais antiga. */
    public List<HistoryRow> findHistory(UUID userId, int limit, long offset) {
        return jdbc.sql("""
                SELECT m.id, m.room_id, r.name AS room_name, m.word, m.end_reason,
                       m.started_at, m.finished_at, mp.score, mp.result
                FROM match_players mp
                JOIN matches m ON m.id = mp.match_id
                JOIN rooms r ON r.id = m.room_id
                WHERE mp.user_id = :userId
                ORDER BY m.finished_at DESC, m.id
                LIMIT :limit OFFSET :offset
                """)
                .param("userId", userId)
                .param("limit", limit)
                .param("offset", offset)
                .query((rs, i) -> new HistoryRow(
                        rs.getObject("id", UUID.class),
                        rs.getObject("room_id", UUID.class),
                        rs.getString("room_name"),
                        rs.getString("word"),
                        EndReason.valueOf(rs.getString("end_reason")),
                        instant(rs, "started_at"),
                        instant(rs, "finished_at"),
                        rs.getInt("score"),
                        MatchResult.valueOf(rs.getString("result"))))
                .list();
    }

    /** Total de partidas do usuário */
    public long countHistory(UUID userId) {
        return jdbc.sql("SELECT count(*) FROM match_players WHERE user_id = :userId")
                .param("userId", userId)
                .query(Long.class)
                .single();
    }
}
