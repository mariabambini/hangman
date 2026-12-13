/*
 * Disponibiliza os endpoints HTTP de criação e gerenciamento de salas.
 * Data última atualização: 11/12/2026
 */

package hangman.room;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import hangman.auth.JwtAuthInterceptor;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/rooms")
/* Recebe requisições HTTP e delega as regras de salas ao serviço. */ 
public class RoomController {
    private final RoomService roomService;

    /* Recebe o serviço responsável pelas operações de salas. */ 
    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    /* Cria uma nova sala a partir do usuário autenticado. */ 
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomResponse.Detail create(
            @Valid @RequestBody CreateRoomRequest request,
            @RequestAttribute(JwtAuthInterceptor.USER_ID_ATTRIBUTE) UUID userId) {
        return roomService.create(request, userId);
    }

    /* Lista todas as salas disponíveis atualmente. */ 
    @GetMapping
    public List<RoomResponse.Summary> listAvailable() {
        return roomService.listAvailable();
    }

    /* Consulta uma sala e seus participantes pelo UUID. */ 
    @GetMapping("/{roomId}")
    public RoomResponse.Detail getById(@PathVariable UUID roomId) {
        return roomService.getById(roomId);
    }

    /* Adiciona o usuário autenticado à sala indicada. */ 
    @PostMapping("/{roomId}/join")
    public RoomResponse.Detail join(
            @PathVariable UUID roomId,
            @RequestAttribute(JwtAuthInterceptor.USER_ID_ATTRIBUTE) UUID userId) {
        return roomService.join(roomId, userId);
    }

    /* Remove o usuário autenticado da sala indicada. */ 
    @PostMapping("/{roomId}/leave")
    public ResponseEntity<RoomResponse.Leave> leave(
            @PathVariable UUID roomId,
            @RequestAttribute(JwtAuthInterceptor.USER_ID_ATTRIBUTE) UUID userId) {
        RoomResponse.Detail room = roomService.leave(roomId, userId);
        // null = o último jogador saiu e a sala foi apagada.
        return ResponseEntity.ok(new RoomResponse.Leave(room == null, room));
    }

    /* Sala em que o usuário autenticado está agora; 204 se não está em nenhuma. */
    @GetMapping("/current")
    public ResponseEntity<RoomResponse.Detail> current(
            @RequestAttribute(JwtAuthInterceptor.USER_ID_ATTRIBUTE) UUID userId) {
        RoomResponse.Detail room = roomService.findCurrent(userId);
        return room == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(room);
    }
}
