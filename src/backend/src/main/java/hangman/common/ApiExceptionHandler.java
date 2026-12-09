package hangman.common;

import hangman.auth.InvalidCredentialsException;
import hangman.auth.InvalidTokenException;
import hangman.auth.UsernameAlreadyExistsException;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Intercepta as exceções lançadas pelos controllers e as converte em respostas
 * HTTP com o status adequado e um corpo JSON no formato {@link ApiError}.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    /**
     * Username já cadastrado: responde 409 (Conflict).
     */
    @ExceptionHandler(UsernameAlreadyExistsException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError handleUsernameExists(UsernameAlreadyExistsException ex) {
        return new ApiError(ex.getMessage());
    }

    /**
     * Login com usuário inexistente ou senha errada: responde 401 (Unauthorized),
     * sempre com a mesma mensagem.
     */
    @ExceptionHandler(InvalidCredentialsException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ApiError handleInvalidCredentials(InvalidCredentialsException ex) {
        return new ApiError(ex.getMessage());
    }

    /**
     * Corpo da requisição inválido (falha no {@code @Valid}): responde 400
     * (Bad Request), listando cada campo com erro no formato "campo: mensagem".
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return new ApiError(message);
    }

    /**
     * Token JWT ausente ou inválido em rota protegida: responde 401
     * (Unauthorized).
     */
    @ExceptionHandler(InvalidTokenException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ApiError handleInvalidToken(InvalidTokenException ex) {
        return new ApiError(ex.getMessage());
    }
}