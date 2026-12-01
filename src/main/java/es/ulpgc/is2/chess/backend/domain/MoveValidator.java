package es.ulpgc.is2.chess.backend.domain;

public class MoveValidator {

    public boolean isValidMove(Board board, Position from, Position to, PieceColor currentTurn) {
        if (from.equals(to)) {
            return false;
        }

        Piece piece = board.pieceAt(from).orElse(null);
        if (piece == null || piece.color() != currentTurn) {
            return false;
        }

        Piece target = board.pieceAt(to).orElse(null);
        if (target != null && target.color() == currentTurn) {
            return false;
        }

        int dRow = to.row() - from.row();
        int dCol = to.col() - from.col();
        int absRow = Math.abs(dRow);
        int absCol = Math.abs(dCol);

        return switch (piece.type()) {
            case PAWN -> isValidPawnMove(board, from, to, piece.color(), target != null, dRow, dCol, absCol);
            case ROOK -> (dRow == 0 || dCol == 0) && board.isPathClear(from, to);
            case BISHOP -> (absRow == absCol) && board.isPathClear(from, to);
            case QUEEN -> (dRow == 0 || dCol == 0 || absRow == absCol) && board.isPathClear(from, to);
            case KNIGHT -> (absRow == 2 && absCol == 1) || (absRow == 1 && absCol == 2);
            case KING -> absRow <= 1 && absCol <= 1;
        };
    }

    private boolean isValidPawnMove(Board board, Position from, Position to, PieceColor color,
                                    boolean isCapture, int dRow, int dCol, int absCol) {
        int direction = (color == PieceColor.WHITE) ? -1 : 1;
        int startRow = (color == PieceColor.WHITE) ? 6 : 1;

        if (!isCapture && dCol == 0) {
            if (dRow == direction) {
                return true;
            }
            if (from.row() == startRow && dRow == 2 * direction) {
                return board.isPathClear(from, to);
            }
        }
        return isCapture && absCol == 1 && dRow == direction;
    }
}