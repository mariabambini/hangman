/**
 * Mensagem enviada pelo servidor pelo WebSocket.
 * Data última atualização: 11/12/2026
 */
package hangman.ws;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Envelope das mensagens que o servidor envia ao cliente (ROOM_STATE,
 * PLAYER_JOINED, LETTER_GUESSED, ERROR...). Campos nulos não aparecem no JSON.
 *
 * @param type      tipo da mensagem
 * @param roomId    sala a que a mensagem se refere (ausente no ERROR)
 * @param requestId pedido do cliente a que esta mensagem responde (só no ERROR)
 * @param payload   conteúdo; qualquer objeto, convertido para JSON pelo Jackson
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ServerMessage(String type, UUID roomId, String requestId, Object payload) {

    /** Cópia desta mensagem respondendo ao pedido indicado. */
    public ServerMessage withRequestId(String requestId) {
        return new ServerMessage(type, roomId, requestId, payload);
    }

    /** Monta a mensagem de erro para o pedido que falhou. */
    public static ServerMessage error(String requestId, String code, String message) {
        return new ServerMessage("ERROR", null, requestId, new ErrorPayload(code, message));
    }

    /**
     * Conteúdo de uma mensagem de erro.
     *
     * @param code    código do erro (ex.: LETTER_ALREADY_GUESSED)
     * @param message descrição para mostrar ao jogador
     */
    public record ErrorPayload(String code, String message) {
    }
}
