package es.ulpgc.is2.chess.backend.domain;

import java.util.Objects;

public record Piece(PieceType type, PieceColor color) {
    public Piece {
        Objects.requireNonNull(type, "Piece type cannot be null");
        Objects.requireNonNull(color, "Piece color cannot be null");
    }

    public static Piece fromCode(String code) {
        PieceColor color = code.startsWith("w") ? PieceColor.WHITE : PieceColor.BLACK;
        return new Piece(PieceType.fromSymbol(code.substring(1)), color);
    }

    public String code() {
        String prefix = (color == PieceColor.WHITE) ? "w" : "b";
        return prefix + type.symbol();
    }
}