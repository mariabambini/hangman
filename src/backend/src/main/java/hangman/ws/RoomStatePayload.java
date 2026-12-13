/**
 * Conteúdo da mensagem ROOM_STATE.
 * Data última atualização: 11/12/2026
 */
package hangman.ws;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import hangman.redis.RoomSnapshot;

/**
 * Estado atual da sala, enviado só ao jogador que pediu JOIN_ROOM. Serve tanto
 * para quem acabou de entrar quanto para quem reconectou no meio da partida.
 *
 * @param roomName   nome da sala
 * @param status     WAITING, PLAYING ou FINISHED
 * @param creatorId  jogador que pode iniciar a partida
 * @param maxPlayers capacidade da sala
 * @param seq        número do último evento da sala; eventos com seq menor ou
 *                   igual a este já estão incluídos neste estado
 * @param players    jogadores presentes na sala
 * @param game       partida atual ou última partida (null se nunca houve uma)
 */
public record RoomStatePayload(
        String roomName,
        String status,
        UUID creatorId,
        int maxPlayers,
        long seq,
        List<Player> players,
        Game game) {

    /**
     * Jogador presente na sala.
     *
     * @param connected sempre true por enquanto; a presença entre instâncias
     *                  depende de guardar quem está conectado no Redis (#23)
     */
    public record Player(UUID id, String username, boolean connected) {
    }

    /**
     * Estado da partida.
     *
     * @param word só vem preenchida quando a partida terminou
     */
    public record Game(
            String matchId,
            String wordState,
            List<String> guessedLetters,
            List<String> wrongLetters,
            String word,
            List<GamePlayer> players) {
    }

    /**
     * Situação de um jogador na partida.
     *
     * @param left true se o jogador saiu da sala durante a partida (os pontos são mantidos)
     */
    public record GamePlayer(UUID id, String username, int score, int lives, boolean left) {
    }

    /** Converte o snapshot lido do Redis (mapas de texto) no formato da mensagem. */
    public static RoomStatePayload from(RoomSnapshot snapshot) {
        Map<String, String> room = snapshot.room();

        List<Player> players = snapshot.players().entrySet().stream()
                .map(e -> new Player(UUID.fromString(e.getKey()), e.getValue(), true))
                .toList();

        return new RoomStatePayload(
                room.get("name"),
                room.get("status"),
                UUID.fromString(room.get("creatorId")),
                Integer.parseInt(room.getOrDefault("maxPlayers", "0")),
                Long.parseLong(room.getOrDefault("seq", "0")),
                players,
                snapshot.game().isEmpty() ? null : gameFrom(snapshot));
    }

    /**
     * Monta a partida. No Redis, os dados de cada jogador ficam em campos
     * name:{id}, score:{id}, lives:{id} e left:{id} do hash da partida.
     */
    private static Game gameFrom(RoomSnapshot snapshot) {
        Map<String, String> game = snapshot.game();
        List<GamePlayer> players = new ArrayList<>();

        for (Map.Entry<String, String> field : game.entrySet()) {
            if (!field.getKey().startsWith("name:")) {
                continue;
            }
            String id = field.getKey().substring("name:".length());
            players.add(new GamePlayer(
                    UUID.fromString(id),
                    field.getValue(),
                    Integer.parseInt(game.getOrDefault("score:" + id, "0")),
                    Integer.parseInt(game.getOrDefault("lives:" + id, "0")),
                    game.containsKey("left:" + id)));
        }

        return new Game(
                game.get("matchId"),
                snapshot.wordState(),
                letters(game.get("guessed")),
                letters(snapshot.wrongLetters()),
                snapshot.word(),
                players);
    }

    /** Separa um texto como "PAE" em ["P", "A", "E"] (lista vazia se null ou vazio). */
    static List<String> letters(String text) {
        if (text == null || text.isEmpty()) {
            return List.of();
        }
        return List.of(text.split(""));
    }
}
