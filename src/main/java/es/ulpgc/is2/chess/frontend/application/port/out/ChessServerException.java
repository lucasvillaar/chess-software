package es.ulpgc.is2.chess.frontend.application.port.out;

/** Any failure reported by the server or caused by losing contact with it. */
public class ChessServerException extends RuntimeException {
    public ChessServerException(String message) {
        super(message);
    }

    public ChessServerException(String message, Throwable cause) {
        super(message, cause);
    }
}
