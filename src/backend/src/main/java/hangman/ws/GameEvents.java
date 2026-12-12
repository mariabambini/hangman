/**
 * Publicação dos eventos de jogo para todas as instâncias.
 * Data última atualização: 11/12/2026
 */
package hangman.ws;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import hangman.match.MatchRecorder;
import hangman.redis.GuessResult;
import hangman.redis.LeaveResult;
import hangman.redis.RoomEventPublisher;
import hangman.redis.RoomSnapshot;
import hangman.redis.RoomStore;
import hangman.redis.ScriptErrorException;

/**
 * Monta e publica no Pub/Sub os eventos que todos os jogadores da sala devem
 * receber, em qualquer instância. Pode ser usado tanto pelo WebSocket quanto
 * pelos endpoints REST (ex.: /leave), para que a mesma ação gere os mesmos
 * eventos.
 */
@Component
public class GameEvents {

    private static final Logger log = LoggerFactory.getLogger(GameEvents.class);

    private final RoomStore roomStore;
    private final RoomEventPublisher publisher;
    private final MatchRecorder matchRecorder;

    /** Recebe o acesso às salas e o publicador do Pub/Sub do Spring. */
    public GameEvents(RoomStore roomStore, RoomEventPublisher publisher, MatchRecorder matchRecorder) {
        this.roomStore = roomStore;
        this.publisher = publisher;
        this.matchRecorder = matchRecorder;
    }

    /** Publica LETTER_GUESSED e, se a tentativa encerrou a partida, GAME_FINISHED. */
    public void letterGuessed(UUID roomId, UUID playerId, GuessResult result) {
        publisher.publish(roomId, new ServerMessage("LETTER_GUESSED", roomId, null,
                LetterGuessedPayload.from(playerId, result)));

        if (result.finished()) {
            gameFinished(roomId, result.matchId(), result.endReason(), result.finishedSeq());
        }
    }

    /**
     * Publica PLAYER_LEFT (se ainda há alguém na sala) e, se a saída encerrou
     * a partida, GAME_FINISHED.
     *
     * @return a mensagem PLAYER_LEFT, para ser enviada também a quem saiu
     */
    public ServerMessage playerLeft(UUID roomId, UUID playerId, LeaveResult result) {
        ServerMessage message = new ServerMessage("PLAYER_LEFT", roomId, null,
                PlayerLeftPayload.from(playerId, result));

        if (!result.roomEmpty()) {
            publisher.publish(roomId, message);
        }
        if (result.finished()) {
            gameFinished(roomId, result.matchId(), result.endReason(), result.finishedSeq());
        }
        return message;
    }

    /**
     * Publica GAME_FINISHED com a palavra e as pontuações, lidas do snapshot
     * (que só revela a palavra depois do fim da partida).
     *
     * Só é chamado por quem recebeu finished=true do Lua, o que acontece para
     * um único chamador; por isso o evento é publicado exatamente uma vez.
     */
    private void gameFinished(UUID roomId, String matchId, String endReason, long finishedSeq) {
        try {
            RoomSnapshot snapshot = roomStore.snapshot(roomId, matchId);

            publisher.publish(roomId, new ServerMessage("GAME_FINISHED", roomId, null,
                    GameFinishedPayload.from(snapshot, endReason, finishedSeq)));
            
            matchRecorder.record(roomId, snapshot);
        } catch (ScriptErrorException e) {
            log.warn("Não foi possível publicar o fim da partida da sala {}: {}", roomId, e.code());
        }
    }
}
