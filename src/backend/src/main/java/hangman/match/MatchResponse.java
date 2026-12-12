/*
 * Define a resposta HTTP para o início de uma partida.
 * Data última atualização: 11/12/2026
 */

package hangman.match;

import java.util.UUID;

import hangman.ws.RoomStatePayload;

/** Estado da partida recém-iniciada, sem revelar a palavra secreta. */
public record MatchResponse(UUID roomId, String roomStatus, RoomStatePayload.Game match) {
}
