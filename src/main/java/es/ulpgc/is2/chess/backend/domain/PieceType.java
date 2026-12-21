package es.ulpgc.is2.chess.backend.domain;

public enum PieceType {
    KING("K"),
    QUEEN("Q"),
    ROOK("R"),
    BISHOP("B"),
    KNIGHT("N"),
    PAWN("P");

    private final String symbol;

    PieceType(String symbol) {
        this.symbol = symbol;
    }

    public static PieceType fromSymbol(String symbol) {
        for (PieceType type : values()) {
            if (type.symbol.equalsIgnoreCase(symbol)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown piece symbol: " + symbol);
    }

    public boolean isPromotable() {
        return this != KING && this != PAWN;
    }

    public String symbol() {
        return symbol;
    }
}
