package es.ulpgc.is2.chess.backend.domain;

import java.util.List;

class CastlingRule implements MoveRule {
    private static final int KING_COL = 4;
    private static final int KINGSIDE_ROOK_COL = 7;
    private static final int QUEENSIDE_ROOK_COL = 0;

    private final AttackDetector attackDetector;

    CastlingRule(AttackDetector attackDetector) {
        this.attackDetector = attackDetector;
    }

    @Override
    public boolean allows(Board board, List<Move> history, Position from, Position to, PieceColor color) {
        Position kingHome = new Position(color.homeRow(), KING_COL);
        if (!from.equals(kingHome) || to.row() != from.row() || Math.abs(to.col() - from.col()) != 2) {
            return false;
        }
        Position rookHome = new Position(from.row(), to.col() > from.col() ? KINGSIDE_ROOK_COL : QUEENSIDE_ROOK_COL);
        return holds(board, kingHome, PieceType.KING, color)
                && holds(board, rookHome, PieceType.ROOK, color)
                && isUntouched(history, kingHome)
                && isUntouched(history, rookHome)
                && board.isPathClear(kingHome, rookHome)
                && isSafePath(board, from, to, color.opposite());
    }

    private boolean holds(Board board, Position position, PieceType type, PieceColor color) {
        return board.pieceAt(position).filter(new Piece(type, color)::equals).isPresent();
    }

    private boolean isUntouched(List<Move> history, Position square) {
        return history.stream().noneMatch(m -> m.from().equals(square) || m.to().equals(square));
    }

    private boolean isSafePath(Board board, Position from, Position to, PieceColor attacker) {
        Position middle = new Position(from.row(), (from.col() + to.col()) / 2);
        return List.of(from, middle, to).stream()
                .noneMatch(square -> attackDetector.isAttacked(board, square, attacker));
    }
}
