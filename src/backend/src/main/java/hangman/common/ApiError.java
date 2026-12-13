/*
 * Corpo JSON padrão das respostas de erro.
 * Data última atualização: 09/12/2026
 */
package hangman.common;

/**
 * Corpo de toda resposta de erro da API, no formato {"message": "..."}.
 */
public record ApiError(String message) {
}
