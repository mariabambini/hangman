/*
 * Verifica os limites e estados Redis das salas.
 * Data última atualização: 11/12/2026
 */

package hangman.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

/** Testa os valores básicos usados pela implementação Redis. */
class RoomTest {

    /** Verifica o limite mínimo permitido para capacidade definida pelo criador. */
    @Test
    void usesRoomCreatorMinimumCapacity() {
        assertEquals(2, Room.MIN_MAX_PLAYERS);
    }

    /** Verifica os estados disponíveis para salas. */
    @Test
    void supportsWaitingFullAndClosedStatuses() {
        assertEquals("WAITING", RoomStatus.WAITING.name());
        assertEquals("FULL", RoomStatus.FULL.name());
        assertEquals("CLOSED", RoomStatus.CLOSED.name());
    }

    /** Verifica os estados usados durante e após uma partida. */
    @Test
    void supportsPlayingAndFinishedStatuses() {
        assertEquals("PLAYING", RoomStatus.PLAYING.name());
        assertEquals("FINISHED", RoomStatus.FINISHED.name());
    }
}
