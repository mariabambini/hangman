/**
 * Deinificação de uma paǵina de resultados
 * Data última atualização: 11/12/2026
 */

package hangman.common;

import java.util.List;

/**
 * Página de resultados em formato JSON
 *
 * @param page       número da página, começando em 0
 * @param totalItems total de itens em todas as páginas
 */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {
}
