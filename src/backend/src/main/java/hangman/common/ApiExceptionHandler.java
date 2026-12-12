/*
 * Converte exceções em respostas HTTP de erro.
 * Data última atualização: 11/12/2026
 */

package hangman.common;

import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import hangman.auth.AuthExceptions;
import hangman.room.RoomExceptions;

/**
 * Intercepta as exceções lançadas pelos controllers e as converte em respostas
 * HTTP com o status adequado e um corpo JSON no formato {@link ApiError}.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    /**
     * Username já cadastrado: responde 409 (Conflict).
     */
    @ExceptionHandler(AuthExceptions.UsernameAlreadyExists.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError handleUsernameExists(AuthExceptions.UsernameAlreadyExists ex) {
        return new ApiError(ex.getMessage());
    }

    /**
     * Login com usuário inexistente ou senha errada: responde 401 (Unauthorized),
     * sempre com a mesma mensagem.
     */
    @ExceptionHandler(AuthExceptions.InvalidCredentials.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ApiError handleInvalidCredentials(AuthExceptions.InvalidCredentials ex) {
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
    @ExceptionHandler(AuthExceptions.InvalidToken.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ApiError handleInvalidToken(AuthExceptions.InvalidToken ex) {
        return new ApiError(ex.getMessage());
    }

    /**
     * Sala inexistente: responde 404 (Not Found).
     */
    @ExceptionHandler(RoomExceptions.RoomNotFound.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError handleRoomNotFound(RoomExceptions.RoomNotFound ex) {
        return new ApiError(ex.getMessage());
    }

    /**
     * Sala cheia ou indisponível: responde 409 (Conflict).
     */
    @ExceptionHandler(RoomExceptions.RoomCapacity.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError handleRoomCapacity(RoomExceptions.RoomCapacity ex) {
        return new ApiError(ex.getMessage());
    }

    /**
     * Estado inválido de participante: responde 409 (Conflict).
     */
    @ExceptionHandler(RoomExceptions.RoomParticipant.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError handleRoomParticipant(RoomExceptions.RoomParticipant ex) {
        return new ApiError(ex.getMessage());
    }

    /**
     * Parâmetro com tipo errado responde 400 (Bad Request).
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return new ApiError("Parâmetro inválido: " + ex.getName());
    }
}
