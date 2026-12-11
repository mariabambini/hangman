/*
 * Conteúdo da mensagem PLAYER_JOINED enviada pelo servidor.
 * Data última atualização: 11/12/2026
 */
package hangman.ws;

import java.util.UUID;

/** Dados do jogador que entrou e sequência do evento da sala. */
public record PlayerJoinedPayload(Player player, long seq) {

    /** Dados públicos do jogador conectado à sala. */
    public record Player(UUID id, String username, boolean connected) {
    }
}
