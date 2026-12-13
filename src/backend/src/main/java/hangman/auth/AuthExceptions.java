/*
 * Exceções de autenticação, convertidas em respostas HTTP no ApiExceptionHandler.
 * Data última atualização: 10/12/2026
 */
package hangman.auth;

/**
 * Agrupa as exceções de autenticação.
 */
public final class AuthExceptions {

    private AuthExceptions() {
    }

    /**
     * Lançada quando uma rota protegida é chamada sem token JWT ou com um token
     * inválido (falso, vencido ou malformado). Vira 401.
     */
    public static class InvalidToken extends RuntimeException {
        public InvalidToken() {
            super("Token ausente ou inválido");
        }
    }

    /**
     * Lançada no login quando o usuário não existe ou a senha está errada.
     * Vira 401, sempre com a mesma mensagem.
     */
    public static class InvalidCredentials extends RuntimeException {
        public InvalidCredentials() {
            super("Usuário ou senha inválidos");
        }
    }

    /**
     * Lançada no cadastro quando o username já está em uso. Vira 409.
     */
    public static class UsernameAlreadyExists extends RuntimeException {
        public UsernameAlreadyExists(String username) {
            super("Username já está em uso: " + username);
        }
    }
}
