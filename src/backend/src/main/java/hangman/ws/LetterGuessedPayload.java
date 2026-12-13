/**
 * Conteúdo da mensagem LETTER_GUESSED enviada pelo servidor.
 * Data última atualização: 11/12/2026
 */
package hangman.ws;

import java.util.List;
import java.util.UUID;

import hangman.redis.GuessResult;

/**
 * Resultado de uma tentativa de letra, enviado a todos os jogadores da sala.
 *
 * @param playerId       jogador que tentou a letra
 * @param letter         letra tentada
 * @param correct        se a letra existe na palavra
 * @param wordState      palavra com as letras não descobertas como "_"
 * @param guessedLetters todas as letras já tentadas na partida
 * @param score          pontuação do jogador depois da tentativa
 * @param lives          vidas do jogador depois da tentativa
 * @param eliminated     se o jogador ficou sem vidas
 * @param seq            número do evento, para o cliente ordenar e descartar repetidos
 */
public record LetterGuessedPayload(
        UUID playerId,
        String letter,
        boolean correct,
        String wordState,
        List<String> guessedLetters,
        int score,
        int lives,
        boolean eliminated,
        long seq) {

    /** Monta o conteúdo a partir do resultado do guess.lua. */
    public static LetterGuessedPayload from(UUID playerId, GuessResult result) {
        return new LetterGuessedPayload(
                playerId,
                result.letter(),
                result.correct(),
                result.wordState(),
                RoomStatePayload.letters(result.guessed()),
                result.score(),
                result.lives(),
                result.eliminated(),
                result.seq());
    }
}
