/**
 * Resultado da saída de um jogador da sala no Redis.
 * Data última atualização: 11/12/2026
 */
package hangman.redis;

import java.util.UUID;

/**
 * Resultado devolvido pelo leave.lua.
 *
 * @param username    nome do jogador que saiu
 * @param roomEmpty   se a sala ficou vazia e foi apagada
 * @param creatorId   criador da sala depois da saída (muda se o criador saiu; null se a sala foi apagada)
 * @param seq         número do evento da saída (null se a sala foi apagada)
 * @param finished    se a saída encerrou a partida em andamento
 * @param endReason   motivo do fim da partida (null se ela não terminou)
 * @param finishedSeq número do evento de fim de partida (null se ela não terminou)
 */
public record LeaveResult(
        String username,
        boolean roomEmpty,
        UUID creatorId,
        Long seq,
        boolean finished,
        String endReason,
        Long finishedSeq,
        String matchId) {
}
