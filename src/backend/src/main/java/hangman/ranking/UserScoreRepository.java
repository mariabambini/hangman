/**
 * Repository para acessar a pontuação dos usuários
 * Data última atualização: 11/12/2026
 */


package hangman.ranking;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL da tabela user_scores */
@Repository
public class UserScoreRepository {

    private final JdbcClient jdbc;

    /** Construtor */
    public UserScoreRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Soma a pontuação de uma partida à pontuação do usuário */
    public void addMatch(UUID userId, int score, boolean won, Instant now) {
        jdbc.sql("""
                INSERT INTO user_scores (user_id, total_score, matches_played, wins, updated_at)
                VALUES (:userId, :score, 1, :wins, :now)
                ON CONFLICT (user_id) DO UPDATE SET
                    total_score    = user_scores.total_score + EXCLUDED.total_score,
                    matches_played = user_scores.matches_played + 1,
                    wins           = user_scores.wins + EXCLUDED.wins,
                    updated_at     = EXCLUDED.updated_at
                """)
                .param("userId", userId)
                .param("score", score)
                .param("wins", won ? 1 : 0)
                .param("now", OffsetDateTime.ofInstant(now, ZoneOffset.UTC))
                .update();
    }

    /** Melhores jogadores. Ordenado por pontuação total, depois vitórias, depois username */
    public List<RankingEntryResponse> bestPlayers(int limit) {
        AtomicInteger position = new AtomicInteger();
        return jdbc.sql("""
                SELECT us.user_id, u.username, us.total_score, us.wins, us.matches_played
                FROM user_scores us
                JOIN users u ON u.id = us.user_id
                ORDER BY us.total_score DESC, us.wins DESC, u.username ASC
                LIMIT :limit
                """)
                .param("limit", limit)
                .query((rs, i) -> new RankingEntryResponse(
                        position.incrementAndGet(),
                        rs.getObject("user_id", UUID.class),
                        rs.getString("username"),
                        rs.getLong("total_score"),
                        rs.getInt("wins"),
                        rs.getInt("matches_played")))
                .list();
    }
}
