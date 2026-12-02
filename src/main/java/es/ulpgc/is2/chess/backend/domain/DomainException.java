package es.ulpgc.is2.chess.backend.domain;

public class DomainException extends RuntimeException {
    public DomainException(String message) {
        super(message);
    }
}