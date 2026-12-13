/**
 * Mensagem enviada pelo cliente pelo WebSocket.
 * Data última atualização: 11/12/2026
 */
package hangman.ws;

import java.util.UUID;

import tools.jackson.databind.JsonNode;

/**
 * Envelope das mensagens que chegam do cliente (JOIN_ROOM, LEAVE_ROOM,
 * LETTER_GUESSED).
 *
 * @param type      tipo da mensagem
 * @param requestId identificador do pedido, devolvido no ERROR se ele falhar
 * @param roomId    sala a que a mensagem se refere
 * @param payload   conteúdo; o formato depende do type, por isso fica como JSON
 *                  genérico até o handler saber qual é
 */
public record ClientMessage(String type, String requestId, UUID roomId, JsonNode payload) {
}
