/**
 * Testes para persistência de uma partida
 * Data última atualização: 12/12/2026
 */

package hangman.match;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import hangman.ranking.UserScoreRepository;

/** Testes para a persistência de uma partida */
@Testcontainers
class MatchPersistenceTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");

    static JdbcClient jdbc;
    static MatchPersistence persistence;

    /** Inicializa a conexão */
    @BeforeAll
    static void setUp() {
        PGSimpleDataSource ds = new PGSimpleDataSource();
        ds.setUrl(POSTGRES.getJdbcUrl());
        ds.setUser(POSTGRES.getUsername());
        ds.setPassword(POSTGRES.getPassword());
        Flyway.configure().dataSource(ds).load().migrate();

        jdbc = JdbcClient.create(ds);
        persistence = new MatchPersistence(new MatchRepository(jdbc),
                new UserScoreRepository(jdbc), new ResultCalculator());
    }

    /** Helper para persistir um usuário */
    private static UUID newUser(String name) {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO users (id, username, password_hash, created_at) VALUES (:i, :n, 'x', now())")
                .param("i", id).param("n", name).update();
        return id;
    }

    /** Helper para persistir uma partida */
    private static FinishedMatch match(UUID a, UUID b, int scoreA, int scoreB) {
        Instant now = Instant.now();
        return new FinishedMatch(UUID.randomUUID(), UUID.randomUUID(), "Sala", a, now,
                "SAPO", EndReason.WORD_GUESSED, a, now, now,
                List.of(new FinishedMatch.Player(a, "a", scoreA, 3),
                        new FinishedMatch.Player(b, "b", scoreB, 0)));
    }

    /** Helper para acessar pontuação de um usuárui */
    private static long totalScore(UUID user) {
        return jdbc.sql("SELECT total_score FROM user_scores WHERE user_id = :u")
                .param("u", user).query(Long.class).single();
    }

    /** Garante que partidas salvas mais de vez não atualizem os scores novamente */
    @Test
    void savingTheSameMatchTwice_addsScoreOnlyOnce() {
        UUID a = newUser("idem_a"), b = newUser("idem_b");
        FinishedMatch m = match(a, b, 60, 20);

        persistence.saveFinished(m);
        List<MatchPlayerResponse> second = persistence.saveFinished(m);

        assertEquals(60, totalScore(a));
        assertEquals(20, totalScore(b));
        assertEquals(2, second.size());
        assertEquals(MatchResult.WON, second.get(0).result());
    }

    /** Garante que o resultado de uma mesma partida persistida duas vezes mantenha o da primeira persistência */
    @Test
    void twoMatches_accumulateScoreAndWins() {
        UUID a = newUser("acc_a"), b = newUser("acc_b");

        persistence.saveFinished(match(a, b, 30, 10));
        persistence.saveFinished(match(a, b, 40, 50));

        assertEquals(70, totalScore(a));
        long wins = jdbc.sql("SELECT wins FROM user_scores WHERE user_id = :u")
                .param("u", a).query(Long.class).single();
        assertEquals(1, wins);
    }
}
