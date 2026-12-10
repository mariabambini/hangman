/**
 * Definição de um evento qualquer em uma instância de um Room
 * Criado em: 10/12/2026
 */

package hangman.redis;

import java.time.Instant;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

public record RoomEvent(
        String type,
        UUID roomId,
        long seq,
        JsonNode payload,
        Instant timestamp
) {
}
