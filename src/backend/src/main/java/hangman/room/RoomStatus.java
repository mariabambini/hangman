/*
 * Define os estados possíveis de uma sala de jogo.
 * Data última atualização: 11/12/2026
 */

package hangman.room;

// Representa o status atual de disponibilidade da sala.
public enum RoomStatus {
    WAITING,
    FULL,
    PLAYING,
    FINISHED,
    CLOSED
}
