/**
 * Recebe as conexões WebSocket dos jogadores.
 * Criado em: 11/12/2026
 */
package hangman.ws;

import java.io.IOException;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import hangman.redis.RoomSnapshot;
import hangman.redis.RoomStore;
import hangman.redis.ScriptErrorException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Trata as conexões WebSocket dos jogadores.
 */
@Component
public class GameWSHandler extends TextWebSocketHandler {

    /** Nome do atributo da sessão onde fica a versão segura para várias threads. */
    public static final String SAFE_SESSION = "safeSession";

    /** Tempo máximo (ms) de um envio; se passar disso, a conexão é fechada. */
    private static final int SEND_TIME_LIMIT_MS = 5_000;

    /** Tamanho máximo (bytes) da fila de mensagens à espera de envio. */
    private static final int BUFFER_SIZE_LIMIT = 64 * 1024;

    private static final Logger log = LoggerFactory.getLogger(GameWSHandler.class);

    private final SessionRegistry registry;
    private final RoomStore roomStore;
    private final JsonMapper json;

    /** Recebe o registro, o acesso às salas e o conversor de JSON do Spring (injeção pelo construtor). */
    public GameWSHandler(SessionRegistry registry, RoomStore roomStore, JsonMapper json) {
        this.registry = registry;
        this.roomStore = roomStore;
        this.json = json;
    }

    /**
     * Chamado quando um jogador conecta. Cria a versão da sessão que organiza
     * envios de várias threads e a guarda nos atributos, para que todo envio
     * passe por ela.
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        WebSocketSession safe = new ConcurrentWebSocketSessionDecorator(
                session, SEND_TIME_LIMIT_MS, BUFFER_SIZE_LIMIT);
        session.getAttributes().put(SAFE_SESSION, safe);

        log.info("Usuário {} conectou (sessão {})", userId(session), session.getId());
    }

    /**
     * Chamado a cada mensagem de texto do cliente. Converte o JSON em
     * {@link ClientMessage} e decide o que fazer pelo type. Erros viram uma
     * mensagem ERROR para o cliente, sem fechar a conexão.
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage textMessage) throws Exception {
        ClientMessage message;
        try {
            message = json.readValue(textMessage.getPayload(), ClientMessage.class);
        } catch (JacksonException e) {
            send(session, ServerMessage.error(null, "INVALID_MESSAGE", "Mensagem não é um JSON válido."));
            return;
        }

        if (message.type() == null) {
            send(session, ServerMessage.error(message.requestId(), "INVALID_MESSAGE", "Campo type ausente."));
            return;
        }

        switch (message.type()) {
            case "JOIN_ROOM" -> joinRoom(session, message);
            case "LEAVE_ROOM", "LETTER_GUESSED" ->
                send(session, ServerMessage.error(message.requestId(), "NOT_IMPLEMENTED",
                        "Tipo ainda não implementado: " + message.type()));
            default ->
                send(session, ServerMessage.error(message.requestId(), "UNKNOWN_TYPE",
                        "Tipo desconhecido: " + message.type()));
        }
    }

    /**
     * Associa esta conexão à sala e responde ROOM_STATE. O jogador já precisa
     * estar na sala no Redis (entrou pelo REST); aqui ele só passa a receber os
     * eventos dela por esta conexão.
     *
     * A conexão é registrada ANTES de ler o snapshot: assim nenhum evento
     * publicado entre a leitura e o registro se perde. No pior caso o cliente
     * recebe um evento já incluído no snapshot, e o descarta pelo seq.
     */
    private void joinRoom(WebSocketSession session, ClientMessage message) throws IOException {
        UUID roomId = message.roomId();
        if (roomId == null) {
            send(session, ServerMessage.error(message.requestId(), "INVALID_MESSAGE", "Campo roomId ausente."));
            return;
        }

        registry.register(roomId, safe(session));

        RoomSnapshot snapshot;
        try {
            snapshot = roomStore.snapshot(roomId);
        } catch (ScriptErrorException e) {
            registry.unregister(session);
            send(session, ServerMessage.error(message.requestId(), e.code(), errorMessage(e.code())));
            return;
        }

        if (!snapshot.hasPlayer(userId(session))) {
            registry.unregister(session);
            send(session, ServerMessage.error(message.requestId(), "NOT_IN_ROOM", errorMessage("NOT_IN_ROOM")));
            return;
        }

        send(session, new ServerMessage("ROOM_STATE", roomId, null, RoomStatePayload.from(snapshot)));
        log.info("Usuário {} associou a sessão {} à sala {}", userId(session), session.getId(), roomId);
    }

    /** Chamado quando a conexão termina. */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        registry.unregister(session);
        log.info("Usuário {} desconectou (sessão {}): {}", userId(session), session.getId(), status);
    }

    /** Id do usuário autenticado, guardado na sessão pelo JwtHandshakeInterceptor. */
    private static UUID userId(WebSocketSession session) {
        return (UUID) session.getAttributes().get(JwtHandshakeInterceptor.USER_ID);
    }

    /** Texto para o jogador a partir do código de erro. */
    private static String errorMessage(String code) {
        return switch (code) {
            case "ROOM_NOT_FOUND" -> "Sala não encontrada.";
            case "NOT_IN_ROOM" -> "Você não está nesta sala.";
            default -> "Não foi possível concluir a operação.";
        };
    }

    /**
     * Devolve a versão da sessão que pode receber envios de várias threads ao
     * mesmo tempo. Todo envio para o jogador deve usar esta versão.
     */
    static WebSocketSession safe(WebSocketSession session) {
        return (WebSocketSession) session.getAttributes().get(SAFE_SESSION);
    }

    /** Converte a mensagem para JSON e envia pela versão segura da sessão. */
    private void send(WebSocketSession session, ServerMessage message) throws IOException {
        safe(session).sendMessage(new TextMessage(json.writeValueAsString(message)));
    }
}