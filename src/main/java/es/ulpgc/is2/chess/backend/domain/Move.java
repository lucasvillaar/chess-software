package es.ulpgc.is2.chess.backend.domain;

import java.time.Instant;
import java.util.Objects;

public record Move(Position from, Position to, Piece movedPiece, Piece capturedPiece, Instant timestamp) {
    public Move {
        Objects.requireNonNull(from, "Origin position cannot be null");
        Objects.requireNonNull(to, "Destination position cannot be null");
        Objects.requireNonNull(movedPiece, "Moved piece cannot be null");
        Objects.requireNonNull(timestamp, "Timestamp cannot be null");
        if (from.equals(to)) {
            throw new IllegalArgumentException("Origin and destination cannot be the same square");
        }
    }

    public static Move of(Position from, Position to, Piece movedPiece, Piece capturedPiece) {
        return new Move(from, to, movedPiece, capturedPiece, Instant.now());
    }
}