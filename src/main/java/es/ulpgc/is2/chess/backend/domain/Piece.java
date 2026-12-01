package es.ulpgc.is2.chess.backend.domain;

import java.util.Objects;

public record Piece(PieceType type, PieceColor color) {
    public Piece {
        Objects.requireNonNull(type, "Piece type cannot be null");
        Objects.requireNonNull(color, "Piece color cannot be null");
    }

    public String code() {
        String prefix = (color == PieceColor.WHITE) ? "w" : "b";
        return prefix + type.symbol();
    }
}