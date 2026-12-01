package es.ulpgc.is2.chess.backend.domain;

public record Position(int row, int col) {
    public Position {
        if (row < 0 || row > 7 || col < 0 || col > 7) {
            throw new IllegalArgumentException("Position out of board bounds: (" + row + ", " + col + ")");
        }
    }

    public static Position fromAlgebraic(String notation) {
        if (notation == null || notation.length() != 2) {
            throw new IllegalArgumentException("Invalid algebraic notation: " + notation);
        }
        char file = Character.toLowerCase(notation.charAt(0));
        char rank = notation.charAt(1);
        int col = file - 'a';
        int row = 8 - Character.getNumericValue(rank);
        return new Position(row, col);
    }

    public String toAlgebraic() {
        char file = (char) ('a' + col);
        int rank = 8 - row;
        return "" + file + rank;
    }
}