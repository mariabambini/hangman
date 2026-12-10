/**
 * Nomes de todas as chaves do Redis
 * Criado em: 10/12/2026
 */

package hangman.redis;

import java.util.UUID;

/**
 * Chave                  Tipo     Conteúdo
 * 
 * room:{id}              Hash     name, status, creatorId, maxPlayers, createdAt, seq
 * room:{id}:players      Hash     userId -> username
 * room:{id}:game         Hash     matchId, word, guessed, startedAt, startedBy, endReason e finishedAT;
 *                                 por jogador: name:{userId}, score:{userId}, lives:{userId}, left:{userId}
 * rooms:index            ZSet     roomId
 * user:{userId}:room     String   roomId
 * events:room:{id}       Pub/Sub  JSON 
 */
public final class RedisKeys {

    /** Índice das salas para listagem */
    public static final String ROOMS_INDEX = "rooms:index";

    /** Padrão assinado por cada instância de Room para receber os eventos de todas as salas */
    public static final String EVENTS_PATTERN = "events:room:*";

    private RedisKeys() {
    }

    public static String room(UUID roomId) {
        return "room:" + roomId;
    }

    public static String players(UUID roomId) {
        return "room:" + roomId + ":players";
    }

    public static String game(UUID roomId) {
        return "room:" + roomId + ":game";
    }

    public static String userRoom(UUID userId) {
        return "user:" + userId + ":room";
    }

    public static String events(UUID roomId) {
        return "events:room:" + roomId;
    }
}
