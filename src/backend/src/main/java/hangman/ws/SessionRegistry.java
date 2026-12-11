/**
 * Registro das conexões WebSocket desta instância em cada sala.
 * Criado em: 11/12/2026
 */
package hangman.ws;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

/**
 * Guarda quais conexões (sessões WebSocket) desta instância estão associadas a
 * cada sala. Cada instância conhece só as próprias conexões; as das outras
 * instâncias são alcançadas pelo Pub/Sub do Redis.
 */
@Component
public class SessionRegistry {

    /** sala -> sessões associadas a ela */
    private final Map<UUID, Set<WebSocketSession>> sessionsByRoom = new ConcurrentHashMap<>();

    /** id da sessão -> sala (caminho inverso, para remover sem percorrer todas as salas) */
    private final Map<String, UUID> roomBySession = new ConcurrentHashMap<>();

    /** Associa a sessão à sala (se estava associada a outra, sai dela antes). */
    public void register(UUID roomId, WebSocketSession session) {
        unregister(session);

        sessionsByRoom.compute(roomId, (id, sessions) -> {
            if (sessions == null) {
                sessions = ConcurrentHashMap.newKeySet();
            }
            sessions.add(session);
            return sessions;
        });
        roomBySession.put(session.getId(), roomId);
    }

    /**
     * Esquece a sessão nesta instância (a sala sem sessões é removida).
     * Não tira o jogador da sala no Redis.
     */
    public void unregister(WebSocketSession session) {
        UUID roomId = roomBySession.remove(session.getId());
        if (roomId == null) {
            return; // não estava associada a nenhuma sala
        }

        sessionsByRoom.computeIfPresent(roomId, (id, sessions) -> {
            sessions.remove(session);
            return sessions.isEmpty() ? null : sessions;
        });
    }

    /** Sessões desta instância associadas à sala (vazio se não houver nenhuma). */
    public Set<WebSocketSession> sessionsInRoom(UUID roomId) {
        return sessionsByRoom.getOrDefault(roomId, Set.of());
    }
}
