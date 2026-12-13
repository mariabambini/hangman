/**
 * Testes para os scripts utilizados com o Redis
 * Data última atualização: 10/12/2026
 */

package hangman.redis;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Testes de integração com Testcontainers para os scripts em Lua do Redis */
@Testcontainers
class RedisScriptsTest {

    private static final int TTL_SECONDS = 1800;
    private static final int INITIAL_LIVES = 6;
    private static final int MIN_PLAYERS = 2;
    private static final int POINTS_PER_LETTER = 10;
    private static final int COMPLETION_BONUS = 50;

    @Container
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7"))
            .withExposedPorts(6379);

    private static LettuceConnectionFactory connectionFactory;
    private static StringRedisTemplate redis;
    private static RedisScripts scripts;
    private static JsonMapper json;

    /** Inicializa a conexão, o template do Redis, os scripts me Lua e o serializador */
    @BeforeAll
    static void setUpAll() {
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration(
                REDIS.getHost(), REDIS.getFirstMappedPort());
        connectionFactory = new LettuceConnectionFactory(config);
        connectionFactory.afterPropertiesSet();

        redis = new StringRedisTemplate(connectionFactory);
        redis.afterPropertiesSet();

        scripts = new RedisScripts();
        json = JsonMapper.builder().build();
    }

    /** Encerra as conexões com o Redis após todos os testes */
    @AfterAll
    static void tearDownAll() {
        if (connectionFactory != null) {
            connectionFactory.destroy();
        }
    }

    /** Limpa o Redis antes de cada teste */
    @BeforeEach
    void flushRedis() {
        redis.execute((RedisCallback<Void>) conn -> {
            conn.serverCommands().flushDb();
            return null;
        });
    }

    /** Garante que as tentativas concorrentes da mesma letra aceitem apenas um e rejeitem os demais */
    @Test
    void concurrentSameLetterGuessesSucceedOnlyOnce() throws Exception {
        UUID roomId = UUID.randomUUID();
        List<UUID> players = List.of(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());

        assertThat(createRoom(roomId, players.get(0), "p0", 4).get("ok").asBoolean()).isTrue();
        for (int i = 1; i < players.size(); i++) {
            assertThat(joinRoom(roomId, players.get(i), "p" + i).get("ok").asBoolean()).isTrue();
        }
        assertThat(startGame(roomId, players.get(0), "JAVA", INITIAL_LIVES).get("ok").asBoolean()).isTrue();

        List<JsonNode> results = runConcurrently(players.stream()
                .<Callable<JsonNode>>map(playerId -> () -> guess(roomId, playerId, "A"))
                .toList());

        List<JsonNode> successes = results.stream()
                .filter(r -> r.path("ok").asBoolean(false))
                .toList();
        List<JsonNode> errors = results.stream()
                .filter(r -> r.has("error"))
                .toList();

        assertThat(successes).hasSize(1);
        assertThat(successes.getFirst().get("correct").asBoolean()).isTrue();
        assertThat(successes.getFirst().get("wordState").asString()).isEqualTo("_A_A");
        assertThat(successes.getFirst().get("score").asInt()).isEqualTo(2 * POINTS_PER_LETTER);

        assertThat(errors).hasSize(players.size() - 1);
        assertThat(errors).allSatisfy(e ->
                assertThat(e.get("error").asString()).isEqualTo("LETTER_ALREADY_GUESSED"));
    }

    /** Garante que as tentativas concorrentes que completam a palavra encerrem a partida uma única vez */
    @Test
    void concurrentDistinctGuessesFinishMatchExactlyOnce() throws Exception {
        UUID roomId = UUID.randomUUID();
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        UUID p3 = UUID.randomUUID();

        createRoom(roomId, p1, "alice", 4);
        joinRoom(roomId, p2, "bob");
        joinRoom(roomId, p3, "carol");
        startGame(roomId, p1, "CAT", INITIAL_LIVES);

        List<JsonNode> results = runConcurrently(List.of(
                () -> guess(roomId, p1, "C"),
                () -> guess(roomId, p2, "A"),
                () -> guess(roomId, p3, "T")
        ));

        assertThat(results).allSatisfy(r -> assertThat(r.path("ok").asBoolean(false)).isTrue());

        List<JsonNode> finishers = results.stream()
                .filter(r -> r.path("finished").asBoolean(false))
                .toList();

        assertThat(finishers).hasSize(1);
        JsonNode finisher = finishers.getFirst();
        assertThat(finisher.get("endReason").asString()).isEqualTo("WORD_GUESSED");
        assertThat(finisher.get("wordState").asString()).isEqualTo("CAT");
        assertThat(finisher.get("score").asInt()).isEqualTo(POINTS_PER_LETTER + COMPLETION_BONUS);
        assertThat(finisher.get("finishedSeq").asLong()).isEqualTo(finisher.get("seq").asLong() + 1);

        JsonNode snap = snapshot(roomId);
        assertThat(hgetallToMap(snap.get("room")).get("status")).isEqualTo("FINISHED");
        assertThat(snap.get("word").asString()).isEqualTo("CAT");
    }

    /** Verifica limite de jogadores quando ocorrem entradas concorrentes numa mesma sala e ao reentrar na sala */
    @Test
    void concurrentJoinsRespectMaxPlayersAndAllowIdempotentRejoin() throws Exception {
        UUID roomId = UUID.randomUUID();
        UUID creator = UUID.randomUUID();
        int maxPlayers = 3;

        assertThat(createRoom(roomId, creator, "host", maxPlayers).get("ok").asBoolean()).isTrue();

        List<Callable<JsonNode>> joinTasks = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            UUID userId = UUID.randomUUID();
            String username = "guest-" + i;
            joinTasks.add(() -> joinRoom(roomId, userId, username));
        }

        List<JsonNode> results = runConcurrently(joinTasks);

        long joinedCount = results.stream()
                .filter(r -> r.path("ok").asBoolean(false) && r.path("joined").asBoolean(false))
                .count();
        long fullCount = results.stream()
                .filter(r -> "ROOM_FULL".equals(r.path("error").asString("")))
                .count();

        assertThat(joinedCount).isEqualTo(maxPlayers - 1);
        assertThat(fullCount).isEqualTo(8 - (maxPlayers - 1));
        assertThat(redis.opsForHash().size(RedisKeys.players(roomId))).isEqualTo(maxPlayers);

        // Re-joining a room the user is already in succeeds idempotently without incrementing seq
        long seqBefore = Long.parseLong((String) redis.opsForHash().get(RedisKeys.room(roomId), "seq"));
        JsonNode rejoin = joinRoom(roomId, creator, "host");
        assertThat(rejoin.get("ok").asBoolean()).isTrue();
        assertThat(rejoin.get("joined").asBoolean()).isFalse();
        assertThat(rejoin.get("seq").asLong()).isEqualTo(seqBefore);
    }

    /** Verifica a transferência de criador, preservação da pontuação e encerramento ao sair no meio da partida */
    @Test
    void creatorLeavingMidMatchTransfersCreatorPreservesScoreAndEndsWhenNoActivePlayersLeft() {
        UUID roomId = UUID.randomUUID();
        UUID creator = UUID.randomUUID();
        UUID guest = UUID.randomUUID();

        createRoom(roomId, creator, "alice", 4);
        joinRoom(roomId, guest, "bob");
        startGame(roomId, creator, "CAT", 1);

        // Creator earns points; guest loses their only life
        JsonNode hit = guess(roomId, creator, "C");
        assertThat(hit.get("correct").asBoolean()).isTrue();
        assertThat(hit.get("score").asInt()).isEqualTo(POINTS_PER_LETTER);

        JsonNode miss = guess(roomId, guest, "Z");
        assertThat(miss.get("eliminated").asBoolean()).isTrue();
        assertThat(miss.get("finished").asBoolean()).isFalse();

        // Creator leaves while guest is already eliminated -> transfers leadership and finishes match
        JsonNode leave = leaveRoom(roomId, creator);
        assertThat(leave.get("ok").asBoolean()).isTrue();
        assertThat(leave.get("username").asString()).isEqualTo("alice");
        assertThat(leave.get("creatorId").asString()).isEqualTo(guest.toString());
        assertThat(leave.get("finished").asBoolean()).isTrue();
        assertThat(leave.get("endReason").asString()).isEqualTo("ALL_ELIMINATED");
        assertThat(leave.get("finishedSeq").asLong()).isEqualTo(leave.get("seq").asLong() + 1);

        // Creator's accumulated score is kept in the game hash; lives=0, left=1; user key removed
        Map<Object, Object> gameHash = redis.opsForHash().entries(RedisKeys.game(roomId));
        assertThat(gameHash.get("score:" + creator)).isEqualTo(String.valueOf(POINTS_PER_LETTER));
        assertThat(gameHash.get("lives:" + creator)).isEqualTo("0");
        assertThat(gameHash.get("left:" + creator)).isEqualTo("1");
        assertThat(redis.opsForHash().get(RedisKeys.room(roomId), "creatorId")).isEqualTo(guest.toString());
        assertThat(redis.hasKey(RedisKeys.userRoom(creator))).isFalse();
    }

    /** Verifica a remocão de uma sala quando o último jogador sai */
    @Test
    void lastPlayerLeavingAfterMatchEndsKeepsRoomAsFinishedUntilTtl() {
        UUID roomId = UUID.randomUUID();
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();

        createRoom(roomId, p1, "alice", 4);
        joinRoom(roomId, p2, "bob");
        startGame(roomId, p1, "DOG", INITIAL_LIVES);

        JsonNode firstLeave = leaveRoom(roomId, p1);
        assertThat(firstLeave.get("ok").asBoolean()).isTrue();
        assertThat(firstLeave.path("roomEmpty").asBoolean(false)).isFalse();

        JsonNode lastLeave = leaveRoom(roomId, p2);
        assertThat(lastLeave.get("finished").asBoolean()).isTrue();
        assertThat(lastLeave.get("roomEmpty").asBoolean()).isTrue();
        assertThat(redis.opsForHash().get(RedisKeys.room(roomId), "status")).isEqualTo("FINISHED");
        assertThat(redis.hasKey(RedisKeys.game(roomId))).isTrue();
        assertThat(redis.hasKey(RedisKeys.players(roomId))).isFalse();
        assertThat(redis.hasKey(RedisKeys.userRoom(p1))).isFalse();
        assertThat(redis.hasKey(RedisKeys.userRoom(p2))).isFalse();
        assertThat(redis.opsForZSet().score(RedisKeys.ROOMS_INDEX, roomId.toString())).isNull();
    }

    /** Sala vazia sem partida terminada, tudo é apagado */
    @Test
    void lastPlayerLeavingWithoutMatchDeletesAllRoomKeysAndIndexEntry() {
        UUID roomId = UUID.randomUUID();
        UUID p1 = UUID.randomUUID();

        createRoom(roomId, p1, "alice", 4);

        JsonNode leave = leaveRoom(roomId, p1);
        assertThat(leave.get("roomEmpty").asBoolean()).isTrue();
        assertThat(leave.path("finished").asBoolean(false)).isFalse();
        assertThat(redis.hasKey(RedisKeys.room(roomId))).isFalse();
        assertThat(redis.hasKey(RedisKeys.players(roomId))).isFalse();
        assertThat(redis.hasKey(RedisKeys.game(roomId))).isFalse();
        assertThat(redis.hasKey(RedisKeys.userRoom(p1))).isFalse();
        assertThat(redis.opsForZSet().score(RedisKeys.ROOMS_INDEX, roomId.toString())).isNull();
    }

    /** Garante que salas terminadas não bloqueiem a criação/entrada em novas salas*/
    @Test
    void staleUserRoomKeyDoesNotBlockCreateOrJoinButActiveMembershipDoes() {
        UUID staleCreator = UUID.randomUUID();
        UUID staleJoiner = UUID.randomUUID();
        UUID expiredRoomId = UUID.randomUUID();

        // Simulate stale user:{id}:room keys left behind after an old room expired
        redis.opsForValue().set(RedisKeys.userRoom(staleCreator), expiredRoomId.toString());
        redis.opsForValue().set(RedisKeys.userRoom(staleJoiner), expiredRoomId.toString());

        UUID newRoomId = UUID.randomUUID();
        assertThat(createRoom(newRoomId, staleCreator, "alice", 4).get("ok").asBoolean()).isTrue();
        assertThat(joinRoom(newRoomId, staleJoiner, "bob").get("ok").asBoolean()).isTrue();

        // user:{id}:room has no TTL (-1 means persistent)
        assertThat(redis.getExpire(RedisKeys.userRoom(staleCreator))).isEqualTo(-1L);
        assertThat(redis.getExpire(RedisKeys.userRoom(staleJoiner))).isEqualTo(-1L);

        // Active member is blocked from creating or joining a second room
        UUID secondRoomId = UUID.randomUUID();
        assertThat(createRoom(secondRoomId, staleCreator, "alice", 4).get("error").asString())
                .isEqualTo("ALREADY_IN_ROOM");

        UUID otherHost = UUID.randomUUID();
        assertThat(createRoom(secondRoomId, otherHost, "carol", 4).get("ok").asBoolean()).isTrue();
        assertThat(joinRoom(secondRoomId, staleJoiner, "bob").get("error").asString())
                .isEqualTo("ALREADY_IN_ROOM");
    }

    /** Verifica que o snapshot oculta a palavra durante uma partida */
    @Test
    void snapshotMasksWordDuringPlayingAndRevealsWhenFinished() {
        UUID roomId = UUID.randomUUID();
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();

        createRoom(roomId, p1, "alice", 4);
        joinRoom(roomId, p2, "bob");
        startGame(roomId, p1, "GO", INITIAL_LIVES);

        guess(roomId, p1, "G");
        guess(roomId, p2, "X");

        JsonNode playingSnap = snapshot(roomId);
        assertThat(playingSnap.get("ok").asBoolean()).isTrue();
        assertThat(playingSnap.has("word")).isFalse();
        assertThat(playingSnap.get("wordState").asString()).isEqualTo("G_");
        assertThat(playingSnap.get("wordLength").asInt()).isEqualTo(2);
        assertThat(playingSnap.get("wrongLetters").asString()).isEqualTo("X");

        guess(roomId, p1, "O");

        JsonNode finishedSnap = snapshot(roomId);
        assertThat(finishedSnap.get("word").asString()).isEqualTo("GO");
        assertThat(finishedSnap.get("wordState").asString()).isEqualTo("GO");
    }

    /** Executa o script create_room e devolve a resposta */
    private JsonNode createRoom(UUID roomId, UUID userId, String username, int maxPlayers) {
        Instant now = Instant.now();
        String raw = redis.execute(
                scripts.createRoom,
                List.of(RedisKeys.room(roomId), RedisKeys.players(roomId),
                        RedisKeys.userRoom(userId), RedisKeys.ROOMS_INDEX),
                userId.toString(), username, roomId.toString(), "Sala Teste",
                String.valueOf(maxPlayers), now.toString(),
                String.valueOf(now.toEpochMilli()), String.valueOf(TTL_SECONDS));
        return json.readTree(raw);
    }

    /** Executa o script join e devolve a resposta */
    private JsonNode joinRoom(UUID roomId, UUID userId, String username) {
        String raw = redis.execute(
                scripts.join,
                List.of(RedisKeys.room(roomId), RedisKeys.players(roomId),
                        RedisKeys.userRoom(userId), RedisKeys.game(roomId)),
                userId.toString(), username, roomId.toString(), String.valueOf(TTL_SECONDS));
        return json.readTree(raw);
    }

    /** Executa o script start e devolve a resposta */
    private JsonNode startGame(UUID roomId, UUID userId, String word, int lives) {
        String raw = redis.execute(
                scripts.start,
                List.of(RedisKeys.room(roomId), RedisKeys.players(roomId), RedisKeys.game(roomId)),
                userId.toString(), UUID.randomUUID().toString(), word, Instant.now().toString(),
                String.valueOf(lives), String.valueOf(MIN_PLAYERS), String.valueOf(TTL_SECONDS));
        return json.readTree(raw);
    }

    /** Executa o script guess e devolve a resposta */
    private JsonNode guess(UUID roomId, UUID userId, String letter) {
        String raw = redis.execute(
                scripts.guess,
                List.of(RedisKeys.room(roomId), RedisKeys.players(roomId), RedisKeys.game(roomId)),
                userId.toString(), letter, String.valueOf(POINTS_PER_LETTER),
                String.valueOf(COMPLETION_BONUS), String.valueOf(TTL_SECONDS),
                Instant.now().toString());
        return json.readTree(raw);
    }

    /** Executa o script leave e devolve a resposta */
    private JsonNode leaveRoom(UUID roomId, UUID userId) {
        String raw = redis.execute(
                scripts.leave,
                List.of(RedisKeys.room(roomId), RedisKeys.players(roomId),
                        RedisKeys.userRoom(userId), RedisKeys.ROOMS_INDEX, RedisKeys.game(roomId)),
                userId.toString(), roomId.toString(), String.valueOf(TTL_SECONDS),
                Instant.now().toString());
        return json.readTree(raw);
    }

    /** Executa o script snapshot e devolve a resposta */
    private JsonNode snapshot(UUID roomId) {
        String raw = redis.execute(
                scripts.snapshot,
                List.of(RedisKeys.room(roomId), RedisKeys.players(roomId), RedisKeys.game(roomId)));
        return json.readTree(raw);
    }

    /** Dispara todas as tarefas simultaneamente e valida os resultados */
    private static List<JsonNode> runConcurrently(List<Callable<JsonNode>> tasks) throws Exception {
        CountDownLatch ready = new CountDownLatch(tasks.size());
        CountDownLatch start = new CountDownLatch(1);

        try (ExecutorService pool = Executors.newFixedThreadPool(tasks.size())) {
            List<Future<JsonNode>> futures = new ArrayList<>();
            for (Callable<JsonNode> task : tasks) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await(5, TimeUnit.SECONDS);
                    return task.call();
                }));
            }
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            List<JsonNode> results = new ArrayList<>(tasks.size());
            for (Future<JsonNode> future : futures) {
                results.add(future.get(10, TimeUnit.SECONDS));
            }
            return results;
        }
    }

    /** Helper para converter o array retornado por HGETALL em um map */
    private static Map<String, String> hgetallToMap(JsonNode arrayNode) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i + 1 < arrayNode.size(); i += 2) {
            map.put(arrayNode.get(i).asString(), arrayNode.get(i + 1).asString());
        }
        return map;
    }
}
