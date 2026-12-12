/**
 * Resultado de uma tentativa de letra no Redis.
 * Data última atualização: 11/12/2026
 */
package hangman.redis;

/**
 * Resultado devolvido pelo guess.lua.
 *
 * @param correct     se a letra existe na palavra
 * @param letter      letra tentada
 * @param wordState   palavra com as letras não descobertas como "_"
 * @param guessed     todas as letras já tentadas na partida, na ordem
 * @param score       pontuação do jogador depois da tentativa
 * @param lives       vidas do jogador depois da tentativa
 * @param eliminated  se o jogador ficou sem vidas
 * @param seq         número do evento desta tentativa
 * @param finished    se a tentativa encerrou a partida (verdadeiro para uma única tentativa)
 * @param endReason   WORD_GUESSED ou ALL_ELIMINATED (null se a partida continua)
 * @param finishedSeq número do evento de fim de partida (null se a partida continua)
 */
public record GuessResult(
        boolean correct,
        String letter,
        String wordState,
        String guessed,
        int score,
        int lives,
        boolean eliminated,
        long seq,
        boolean finished,
        String endReason,
        Long finishedSeq,
        String matchId) {
}
