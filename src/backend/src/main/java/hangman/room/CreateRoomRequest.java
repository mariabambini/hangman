/*
 * Recebe e valida os dados enviados ao criar uma sala.
 * Data última atualização: 11/12/2026
 */

package hangman.room;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Modela o nome e a capacidade escolhidos pelo criador da sala.
public record CreateRoomRequest(
        @NotBlank @Size(min = 2, max = 50) String name,
        @Min(2) int maxPlayers) {
}
