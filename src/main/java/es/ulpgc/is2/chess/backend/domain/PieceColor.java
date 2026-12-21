package es.ulpgc.is2.chess.backend.domain;

public enum PieceColor {
    WHITE(-1, 6, 7),
    BLACK(1, 1, 0);

    private final int pawnDirection;
    private final int pawnStartRow;
    private final int homeRow;

    PieceColor(int pawnDirection, int pawnStartRow, int homeRow) {
        this.pawnDirection = pawnDirection;
        this.pawnStartRow = pawnStartRow;
        this.homeRow = homeRow;
    }

    public PieceColor opposite() {
        return this == WHITE ? BLACK : WHITE;
    }

    public int pawnDirection() { return pawnDirection; }
    public int pawnStartRow() { return pawnStartRow; }
    public int homeRow() { return homeRow; }
}
