/*
 * Implementa criação e gerenciamento distribuído de salas usando Redis.
 * Data última atualização: 11/12/2026
 */

package hangman.room;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import hangman.auth.AuthExceptions;
import hangman.redis.LeaveResult;
import hangman.redis.RedisKeys;
import hangman.redis.RedisScripts;
import hangman.redis.RoomEventPublisher;
import hangman.redis.RoomStore;
import hangman.redis.ScriptErrorException;
import hangman.user.User;
import hangman.user.UserRepository;
import hangman.ws.GameEvents;
import hangman.ws.PlayerJoinedPayload;
import hangman.ws.ServerMessage;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Centraliza as operações de salas armazenadas no Redis. */
@Service
public class RoomService {
    private final StringRedisTemplate redis;
    private final RedisScripts scripts;
    private final JsonMapper json;
    private final UserRepository userRepository;
    private final RoomEventPublisher eventPublisher;
    private final RoomStore roomStore;
    private final GameEvents gameEvents;
    private final Duration roomTtl;

    /** Recebe as dependências de Redis, usuários e publicação de eventos. */
    public RoomService(StringRedisTemplate redis, RedisScripts scripts, JsonMapper json,
            UserRepository userRepository, RoomEventPublisher eventPublisher,
            RoomStore roomStore, GameEvents gameEvents,
            @Value("${hangman.redis.room-ttl:30m}") Duration roomTtl) {
        this.redis = redis;
        this.scripts = scripts;
        this.json = json;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
        this.roomStore = roomStore;
        this.gameEvents = gameEvents;
        this.roomTtl = roomTtl;
    }

    /** Cria uma sala no Redis e coloca o usuário autenticado como criador. */
    public RoomResponse.Detail create(CreateRoomRequest request, UUID userId) {
        User user = findUser(userId);
        UUID roomId = UUID.randomUUID();
        Instant now = Instant.now();
        String raw = redis.execute(scripts.createRoom,
                List.of(RedisKeys.room(roomId), RedisKeys.players(roomId),
                        RedisKeys.userRoom(userId), RedisKeys.ROOMS_INDEX),
                userId.toString(), user.getUsername(), roomId.toString(), request.name().trim(),
                String.valueOf(request.maxPlayers()), now.toString(),
                String.valueOf(now.toEpochMilli()), String.valueOf(roomTtl.toSeconds()));
        JsonNode result = readResult(raw);
        handleCreateError(result);
        return getById(roomId);
    }

    /** Lista as salas disponíveis no índice Redis. */
    public List<RoomResponse.Summary> listAvailable() {
        Set<String> roomIds = redis.opsForZSet().reverseRange(RedisKeys.ROOMS_INDEX, 0, -1);
        if (roomIds == null || roomIds.isEmpty()) return List.of();
        List<RoomResponse.Summary> rooms = new ArrayList<>();
        for (String value : roomIds) {
            UUID roomId = UUID.fromString(value);
            if (!redis.hasKey(RedisKeys.room(roomId))) {
                redis.opsForZSet().remove(RedisKeys.ROOMS_INDEX, value);
                continue;
            }
            Map<Object, Object> room = redis.opsForHash().entries(RedisKeys.room(roomId));
            if (room.isEmpty()) {
                redis.opsForZSet().remove(RedisKeys.ROOMS_INDEX, value);
                continue;
            }
            // FINISHED também aceita jogadores: a sala pode ter várias partidas
            RoomStatus status = parseStatus(stringValue(room, "status"));
            if (status == RoomStatus.WAITING || status == RoomStatus.FINISHED) {
                RoomResponse.Summary summary = toSummary(roomId, room);
                if (summary.participantCount() < summary.maxPlayers()) rooms.add(summary);
            }
        }
        return rooms;
    }

    /** Consulta os metadados e participantes de uma sala pelo Redis. */
    public RoomResponse.Detail getById(UUID roomId) {
        String raw = redis.execute(scripts.snapshot,
                List.of(RedisKeys.room(roomId), RedisKeys.players(roomId)));
        JsonNode snapshot = readResult(raw);
        if (snapshot.has("error") && "ROOM_NOT_FOUND".equals(snapshot.path("error").asString())) {
            throw new RoomExceptions.RoomNotFound();
        }
        Map<String, String> room = hgetall(snapshot.path("room"));
        Map<String, String> players = hgetall(snapshot.path("players"));
        List<RoomResponse.Detail.ParticipantResponse> participants = players.entrySet().stream()
                .map(entry -> new RoomResponse.Detail.ParticipantResponse(
                        UUID.fromString(entry.getKey()), entry.getValue()))
                .toList();
        return new RoomResponse.Detail(roomId, room.get("name"), UUID.fromString(room.get("creatorId")),
                parseStatus(room.get("status")), Integer.parseInt(room.get("maxPlayers")),
                participants.size(), Instant.parse(room.get("createdAt")), participants);
    }

    /** Adiciona um usuário à sala usando um script Lua concorrente seguro. */
    public RoomResponse.Detail join(UUID roomId, UUID userId) {
        User user = findUser(userId);
        String raw = redis.execute(scripts.join,
                List.of(RedisKeys.room(roomId), RedisKeys.players(roomId),
                        RedisKeys.userRoom(userId), RedisKeys.matches(roomId)),
                userId.toString(), user.getUsername(), roomId.toString(),
                String.valueOf(roomTtl.toSeconds()));
        JsonNode result = readResult(raw);
        handleJoinError(result);
        if (result.path("joined").asBoolean(false)) {
            long seq = result.path("seq").asLong();
            PlayerJoinedPayload.Player player =
                    new PlayerJoinedPayload.Player(userId, user.getUsername(), true);
            eventPublisher.publish(roomId, new ServerMessage(
                    "PLAYER_JOINED", roomId, null,
                    new PlayerJoinedPayload(player, seq)));
        }
        return getById(roomId);
    }

    /** Remove um usuário da sala usando um script Lua concorrente seguro. */
    public RoomResponse.Detail leave(UUID roomId, UUID userId) {
        findUser(userId);
        try {
            LeaveResult result = roomStore.leave(roomId, userId);
            gameEvents.playerLeft(roomId, userId, result);
            if (result.roomEmpty()) {
                return null;
            }
            return getById(roomId);
        } catch (ScriptErrorException exception) {
            switch (exception.code()) {
                case "ROOM_NOT_FOUND" -> throw new RoomExceptions.RoomNotFound();
                case "NOT_IN_ROOM" -> throw new RoomExceptions.RoomParticipant("Usuário não participa da sala");
                default -> throw new RoomExceptions.RoomParticipant("Não foi possível sair da sala");
            }
        }
    }

    /** Sala em que o usuário está agora, ou null se não está em nenhuma. */
    public RoomResponse.Detail findCurrent(UUID userId) {
        String roomId = redis.opsForValue().get(RedisKeys.userRoom(userId));
        if (roomId == null) {
            return null;
        }
        try {
            RoomResponse.Detail room = getById(UUID.fromString(roomId));
            boolean inside = room.participants().stream().anyMatch(p -> p.id().equals(userId));
            return inside ? room : null;
        } catch (RoomExceptions.RoomNotFound e) {
            return null;
        }
    }

    /** Busca o usuário autenticado pelo banco PostgreSQL. */
    private User findUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(AuthExceptions.InvalidToken::new);
    }

    /** Converte os dados Redis em uma resposta resumida. */
    private RoomResponse.Summary toSummary(UUID roomId, Map<Object, Object> room) {
        int maxPlayers = Integer.parseInt(stringValue(room, "maxPlayers"));
        int participantCount = redis.opsForHash().size(RedisKeys.players(roomId)).intValue();
        UUID creatorId = UUID.fromString(stringValue(room, "creatorId"));
        Instant createdAt = Instant.parse(stringValue(room, "createdAt"));
        return new RoomResponse.Summary(roomId, stringValue(room, "name"), creatorId,
                parseStatus(stringValue(room, "status")), maxPlayers, participantCount, createdAt);
    }

    /** Converte o array HGETALL devolvido pelo Lua em mapa. */
    private Map<String, String> hgetall(JsonNode array) {
        Map<String, String> values = new HashMap<>();
        for (int i = 0; i + 1 < array.size(); i += 2) {
            values.put(array.get(i).asString(), array.get(i + 1).asString());
        }
        return values;
    }

    /** Lê o JSON produzido pelos scripts Lua. */
    private JsonNode readResult(String raw) {
        try { return json.readTree(raw); }
        catch (RuntimeException exception) { throw new IllegalStateException("Resposta inválida do Redis", exception); }
    }

    /** Converte um valor HashObject em texto. */
    private String stringValue(Map<Object, Object> values, String field) {
        return String.valueOf(values.get(field));
    }

    /** Converte o status armazenado no Redis no enum usado pela API. */
    private RoomStatus parseStatus(String status) {
        try { return RoomStatus.valueOf(status); }
        catch (RuntimeException exception) { return RoomStatus.CLOSED; }
    }

    /** Traduz os erros da criação da sala. */
    private void handleCreateError(JsonNode result) {
        if (result.has("error")) throw new RoomExceptions.RoomParticipant("Usuário já participa de outra sala");
    }

    /** Traduz os erros da entrada na sala. */
    private void handleJoinError(JsonNode result) {
        if (!result.has("error")) return;
        switch (result.path("error").asString()) {
            case "ROOM_NOT_FOUND" -> throw new RoomExceptions.RoomNotFound();
            case "ROOM_FULL" -> throw new RoomExceptions.RoomCapacity();
            case "GAME_IN_PROGRESS" -> throw new RoomExceptions.RoomParticipant("A partida já iniciou");
            case "ALREADY_IN_ROOM" -> throw new RoomExceptions.RoomParticipant("Usuário já participa de outra sala");
            default -> throw new RoomExceptions.RoomParticipant("Não foi possível entrar na sala");
        }
    }
}
