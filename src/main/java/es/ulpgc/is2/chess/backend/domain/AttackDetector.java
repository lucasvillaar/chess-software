package es.ulpgc.is2.chess.backend.domain;

class AttackDetector {

    boolean attacks(Board board, Position from, Position to) {
        if (from.equals(to)) {
            return false;
        }
        Piece piece = board.pieceAt(from).orElse(null);
        if (piece == null) {
            return false;
        }

        int dRow = to.row() - from.row();
        int absRow = Math.abs(dRow);
        int absCol = Math.abs(to.col() - from.col());
        boolean straight = absRow == 0 || absCol == 0;
        boolean diagonal = absRow == absCol;

        return switch (piece.type()) {
            case PAWN -> absCol == 1 && dRow == piece.color().pawnDirection();
            case KNIGHT -> (absRow == 2 && absCol == 1) || (absRow == 1 && absCol == 2);
            case KING -> absRow <= 1 && absCol <= 1;
            case ROOK -> straight && board.isPathClear(from, to);
            case BISHOP -> diagonal && board.isPathClear(from, to);
            case QUEEN -> (straight || diagonal) && board.isPathClear(from, to);
        };
    }

    boolean isAttacked(Board board, Position square, PieceColor attacker) {
        for (Position from : board) {
            if (board.hasPieceOf(from, attacker) && attacks(board, from, square)) {
                return true;
            }
        }
        return false;
    }

    boolean isInCheck(Board board, PieceColor color) {
        return board.findKing(color)
                .map(king -> isAttacked(board, king, color.opposite()))
                .orElse(false);
    }
}
