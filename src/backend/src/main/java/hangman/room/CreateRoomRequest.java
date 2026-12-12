/*
 * Recebe e valida os dados enviados ao criar uma sala.
 * Data última atualização: 12/12/2026
 */

package hangman.room;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Modela o nome e a capacidade escolhidos pelo criador da sala.
public record CreateRoomRequest(
        @NotBlank @Size(min = 2, max = 50) String name,
        @Min(value = Room.MIN_PLAYERS, message = "deve ser no mínimo 2 jogadores")
        @Max(value = Room.MAX_PLAYERS, message = "o limite global é de 20 participantes por sala")
        int maxPlayers) {
}
