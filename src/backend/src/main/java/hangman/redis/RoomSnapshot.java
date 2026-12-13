/**
 * Estado de uma sala lido do Redis.
 * Data última atualização: 11/12/2026
 */
package hangman.redis;

import java.util.Map;
import java.util.UUID;

/**
 * Estado de uma sala devolvido pelo snapshot.lua, com as listas do HGETALL já
 * convertidas em mapas. A palavra só vem preenchida quando a partida terminou.
 *
 * @param room         dados da sala (name, status, creatorId, maxPlayers, createdAt, seq)
 * @param players      jogadores presentes: userId -> username
 * @param game         estado da partida atual, sem a palavra (vazio se não houver partida)
 * @param wordState    palavra com as letras não descobertas como "_" (null se não houver partida)
 * @param wrongLetters letras tentadas que não estão na palavra (null se não houver partida)
 * @param word         palavra da partida (null, a menos que a partida tenha terminado)
 */
public record RoomSnapshot(
        Map<String, String> room,
        Map<String, String> players,
        Map<String, String> game,
        String wordState,
        String wrongLetters,
        String word) {

    /** Diz se o usuário está entre os jogadores da sala. */
    public boolean hasPlayer(UUID userId) {
        return players.containsKey(userId.toString());
    }
}
