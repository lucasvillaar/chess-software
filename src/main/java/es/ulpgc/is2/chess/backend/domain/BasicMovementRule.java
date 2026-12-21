package es.ulpgc.is2.chess.backend.domain;

import java.util.List;

class BasicMovementRule implements MoveRule {
    private final AttackDetector attackDetector;

    BasicMovementRule(AttackDetector attackDetector) {
        this.attackDetector = attackDetector;
    }

    @Override
    public boolean allows(Board board, List<Move> history, Position from, Position to, PieceColor color) {
        boolean isPawn = board.pieceAt(from).filter(p -> p.type() == PieceType.PAWN).isPresent();
        if (!isPawn) {
            return attackDetector.attacks(board, from, to);
        }
        return board.isEmpty(to)
                ? isPawnAdvance(board, from, to, color)
                : attackDetector.attacks(board, from, to);
    }

    private boolean isPawnAdvance(Board board, Position from, Position to, PieceColor color) {
        if (from.col() != to.col()) {
            return false;
        }
        int dRow = to.row() - from.row();
        int direction = color.pawnDirection();
        return dRow == direction
                || (from.row() == color.pawnStartRow() && dRow == 2 * direction && board.isPathClear(from, to));
    }
}
