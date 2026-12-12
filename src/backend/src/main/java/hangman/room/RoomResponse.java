/*
 * Respostas HTTP usadas pela API de salas.
 * Data última atualização: 11/12/2026
 */

package hangman.room;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Agrupa as representações detalhada e resumida de uma sala. */
public final class RoomResponse {

    /** Impede instanciamento desta classe de respostas. */
    private RoomResponse() {
    }

    /** Representa todos os dados necessários para visualizar uma sala. */
    public record Detail(
            UUID id,
            String name,
            UUID ownerId,
            RoomStatus status,
            int maxPlayers,
            int participantCount,
            Instant createdAt,
            List<ParticipantResponse> participants) {

        /** Identifica um participante sem expor dados sensíveis. */
        public record ParticipantResponse(UUID id, String username) {
        }
    }

    /** Representa os dados usados na listagem de salas. */
    public record Summary(
            UUID id,
            String name,
            UUID ownerId,
            RoomStatus status,
            int maxPlayers,
            int participantCount,
            Instant createdAt) {
    }

    /** Confirma a saída e informa se a sala foi removida por ficar vazia. */
    public record Leave(boolean roomDeleted, Detail room) {
    }
}
