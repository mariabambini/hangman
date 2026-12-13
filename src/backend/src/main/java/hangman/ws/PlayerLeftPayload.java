/**
 * Conteúdo da mensagem PLAYER_LEFT enviada pelo servidor.
 * Data última atualização: 11/12/2026
 */
package hangman.ws;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;

import hangman.redis.LeaveResult;

/**
 * Saída de um jogador da sala. Campos nulos não aparecem no JSON.
 *
 * @param playerId  jogador que saiu
 * @param username  nome do jogador que saiu
 * @param creatorId criador da sala depois da saída (muda se o criador saiu;
 *                  ausente se a sala ficou vazia)
 * @param seq       número do evento (ausente se a sala ficou vazia)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PlayerLeftPayload(UUID playerId, String username, UUID creatorId, Long seq) {

    /** Monta o conteúdo a partir do resultado do leave.lua. */
    public static PlayerLeftPayload from(UUID playerId, LeaveResult result) {
        return new PlayerLeftPayload(playerId, result.username(), result.creatorId(), result.seq());
    }
}
