/*
 * Implementa o ciclo de vida das partidas armazenadas no Redis.
 * Data última atualização: 11/12/2026
 */

package hangman.match;

import java.util.UUID;

import org.springframework.stereotype.Service;

import hangman.redis.RoomEventPublisher;
import hangman.redis.RoomSnapshot;
import hangman.redis.RoomStore;
import hangman.redis.ScriptErrorException;
import hangman.room.RoomExceptions;
import hangman.ws.RoomStatePayload;
import hangman.ws.ServerMessage;

/** Coordena o início de uma partida distinta dentro de uma sala. */
@Service
public class MatchService {
    private final RoomStore roomStore;
    private final RoomEventPublisher eventPublisher;
    private final MatchWordSelector wordSelector;

    /** Recebe o armazenamento compartilhado, o publicador de eventos e a lista de palavras. */
    public MatchService(RoomStore roomStore, RoomEventPublisher eventPublisher,
            MatchWordSelector wordSelector) {
        this.roomStore = roomStore;
        this.eventPublisher = eventPublisher;
        this.wordSelector = wordSelector;
    }

    /** Inicia a partida atual e publica seu estado inicial sem expor a palavra. */
    public MatchResponse start(UUID roomId, UUID userId) {
        String word = wordSelector.select();
        try {
            String matchId = roomStore.start(roomId, userId, word);
            RoomSnapshot snapshot = roomStore.snapshot(roomId, matchId);
            RoomStatePayload roomState = RoomStatePayload.from(snapshot);
            eventPublisher.publish(roomId,
                    new ServerMessage("GAME_STARTED", roomId, null, roomState));
            return new MatchResponse(roomId, roomState.status(), roomState.game());
        } catch (ScriptErrorException exception) {
            throw translate(exception);
        }
    }

    /** Traduz as regras atômicas do Redis em erros HTTP de domínio. */
    private static RuntimeException translate(ScriptErrorException exception) {
        return switch (exception.code()) {
            case "ROOM_NOT_FOUND" -> new RoomExceptions.RoomNotFound();
            case "NOT_IN_ROOM" -> new RoomExceptions.RoomParticipant("Usuário não participa da sala");
            case "NOT_ROOM_CREATOR" -> new RoomExceptions.RoomParticipant("Somente o criador pode iniciar a partida");
            case "GAME_IN_PROGRESS" -> new RoomExceptions.RoomParticipant("Já existe uma partida em andamento");
            case "NOT_ENOUGH_PLAYERS" -> new RoomExceptions.RoomParticipant("São necessários pelo menos 2 jogadores");
            default -> new RoomExceptions.RoomParticipant("Não foi possível iniciar a partida");
        };
    }
}
