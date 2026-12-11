/*
 * Constantes e metadados não persistidos da funcionalidade de salas.
 * Data última atualização: 11/12/2026
 */

package hangman.room;

/** Mantém os limites compartilhados pela criação de salas. */
public final class Room {
    /** Capacidade mínima permitida para uma sala. */
    public static final int MIN_MAX_PLAYERS = 2;

    /** Impede instanciamento desta classe utilitária. */
    private Room() {
    }
}
