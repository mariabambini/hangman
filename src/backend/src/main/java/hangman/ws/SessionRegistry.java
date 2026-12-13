/**
 * Registro das conexões WebSocket desta instância em cada sala.
 * Data última atualização: 11/12/2026
 */
package hangman.ws;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

/**
 * Guarda quais conexões (sessões WebSocket) desta instância estão associadas a
 * cada sala. Cada instância conhece só as próprias conexões; as das outras
 * instâncias são alcançadas pelo Pub/Sub do Redis.
 *
 * As sessões são identificadas pelo id, e não pelo objeto: a sessão original e
 * a versão segura para várias threads (o decorator) são objetos diferentes,
 * mas têm o mesmo id.
 */
@Component
public class SessionRegistry {

    /** sala -> (id da sessão -> sessão) */
    private final Map<UUID, Map<String, WebSocketSession>> sessionsByRoom = new ConcurrentHashMap<>();

    /** id da sessão -> sala (caminho inverso, para remover sem percorrer todas as salas) */
    private final Map<String, UUID> roomBySession = new ConcurrentHashMap<>();

    /** Associa a sessão à sala (se estava associada a outra, sai dela antes). */
    public void register(UUID roomId, WebSocketSession session) {
        unregister(session);

        sessionsByRoom.compute(roomId, (id, sessions) -> {
            if (sessions == null) {
                sessions = new ConcurrentHashMap<>();
            }
            sessions.put(session.getId(), session);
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
            sessions.remove(session.getId());
            return sessions.isEmpty() ? null : sessions;
        });
    }

    /** Sessões desta instância associadas à sala (vazio se não houver nenhuma). */
    public Collection<WebSocketSession> sessionsInRoom(UUID roomId) {
        Map<String, WebSocketSession> sessions = sessionsByRoom.get(roomId);
        return sessions == null ? List.of() : sessions.values();
    }
}
