/*
 * Nomes de todas as chaves do Redis
 * Data última atualização: 10/12/2026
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
 * room:{id}                Hash   campo currentMatchId aponta para a partida mais recente
 * room:{id}:match:{matchId} Hash   estado independente de cada partida;
 *                                 por jogador: name:{userId}, score:{userId}, lives:{userId}, left:{userId}
 * room:{id}:matches       List     IDs das partidas, da mais recente para a mais antiga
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

    /** Retorna o nome legado usado por testes antigos dos scripts Redis. */
    public static String game(UUID roomId) {
        return "room:" + roomId + ":game";
    }

    /** Retorna o hash independente de uma partida pertencente à sala. */
    public static String match(UUID roomId, String matchId) {
        return "room:" + roomId + ":match:" + matchId;
    }

    /** Retorna o índice das partidas pertencentes à sala. */
    public static String matches(UUID roomId) {
        return "room:" + roomId + ":matches";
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
