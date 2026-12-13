/**
 * Erro devolvido por um script Lua do Redis.
 * Data última atualização: 11/12/2026
 */
package hangman.redis;

/**
 * Erro que um script Lua devolveu no formato {"error": "CODIGO"}
 * (ex.: ROOM_NOT_FOUND, NOT_IN_ROOM, LETTER_ALREADY_GUESSED).
 */
public class ScriptErrorException extends RuntimeException {

    private final String code;

    /** Cria a exceção com o código devolvido pelo script. */
    public ScriptErrorException(String code) {
        super(code);
        this.code = code;
    }

    /** Código do erro devolvido pelo script. */
    public String code() {
        return code;
    }
}
