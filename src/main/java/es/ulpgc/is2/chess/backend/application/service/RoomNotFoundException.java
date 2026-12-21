package es.ulpgc.is2.chess.backend.application.service;

import es.ulpgc.is2.chess.backend.domain.DomainException;

public class RoomNotFoundException extends DomainException {
    public RoomNotFoundException(String message) {
        super(message);
    }
}
