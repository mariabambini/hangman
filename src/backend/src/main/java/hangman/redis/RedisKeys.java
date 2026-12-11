/*
 * Nomes de todas as chaves do Redis
 * Criado em: 10/12/2026
 */
package hangman.redis;

import java.util.UUID;

/**
 * Nomes de todas as chaves usadas no Redis
 *
 * <pre>
 * Chave                  Tipo     Conteúdo
 * room:{id}              Hash     name, status, creatorId, maxPlayers, createdAt, seq
 * room:{id}:players      Hash     userId -> username
 * room:{id}:game         Hash     matchId, word, guessed, startedAt, startedBy, endReason e finishedAt;
 *                                 por jogador: name:{userId}, score:{userId}, lives:{userId}, left:{userId}
 * rooms:index            ZSet     roomId
 * user:{userId}:room     String   roomId (sem TTL; os scripts validam a presença em room:{id}:players)
 * events:room:{id}       Pub/Sub  JSON de ServerMessage
 * </pre>
 */

public final class RedisKeys {

    /** Índice das salas para listagem */
    public static final String ROOMS_INDEX = "rooms:index";

    /** Prefixo do canal Pub/Sub de eventos de uma sala */
    public static final String EVENTS_PREFIX = "events:room:";

    /** Padrão assinado por cada instância para receber os eventos de todas as salas */
    public static final String EVENTS_PATTERN = EVENTS_PREFIX + "*";

    /** Construtor */
    private RedisKeys() {
    }

    /** Retorna a chave do hash de metadados da sala */
    public static String room(UUID roomId) {
        return "room:" + roomId;
    }

    /** Retorna a chave do hash de de jogadores presentes na sala */
    public static String players(UUID roomId) {
        return "room:" + roomId + ":players";
    }

    /** Retorna a chave do hash de estado da partida atual da sala */
    public static String game(UUID roomId) {
        return "room:" + roomId + ":game";
    }

    /** Retorna a chave que associa o usuário à sala em que ele está */
    public static String userRoom(UUID userId) {
        return "user:" + userId + ":room";
    }

    /** Retorna o nome do canal Pub/Sub de eventos da sala */
    public static String events(UUID roomId) {
        return EVENTS_PREFIX + roomId;
    }
}
