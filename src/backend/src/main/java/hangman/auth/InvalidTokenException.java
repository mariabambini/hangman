package hangman.auth;

/**
 * Lançada quando uma rota protegida é chamada sem token JWT ou com um token
 * inválido (falso, vencido ou malformado). Vira 401 no ApiExceptionHandler.
 */
public class InvalidTokenException extends RuntimeException {
    public InvalidTokenException() {
        super("Token ausente ou inválido");
    }
}