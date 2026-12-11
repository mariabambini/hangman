/*
 * Exceções de salas, convertidas em respostas HTTP no ApiExceptionHandler.
 * Data última atualização: 11/12/2026
 */

package hangman.room;

/** Agrupa as exceções relacionadas às salas. */
public final class RoomExceptions {

    /** Impede instanciamento da classe de agrupamento. */
    private RoomExceptions() {
    }

    /** Indica que a sala não existe. */
    public static class RoomNotFound extends RuntimeException {
        public RoomNotFound() {
            super("Sala não encontrada");
        }
    }

    /** Indica que a sala está cheia ou indisponível. */
    public static class RoomCapacity extends RuntimeException {
        public RoomCapacity() {
            super("Sala cheia ou indisponível");
        }
    }

    /** Indica um estado inválido do usuário em relação à sala. */
    public static class RoomParticipant extends RuntimeException {
        public RoomParticipant(String message) {
            super(message);
        }
    }
}
