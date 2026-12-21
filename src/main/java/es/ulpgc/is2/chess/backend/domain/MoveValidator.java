package es.ulpgc.is2.chess.backend.domain;

import java.util.List;

public class MoveValidator {
    private final AttackDetector attackDetector = new AttackDetector();
    private final List<MoveRule> rules = List.of(
            new BasicMovementRule(attackDetector),
            new CastlingRule(attackDetector)
    );

    public boolean isValidMove(Board board, List<Move> history, Position from, Position to, PieceColor currentTurn) {
        if (!board.hasPieceOf(from, currentTurn) || board.hasPieceOf(to, currentTurn)) {
            return false;
        }
        return rules.stream().anyMatch(rule -> rule.allows(board, history, from, to, currentTurn))
                && !exposesOwnKing(board, from, to, currentTurn);
    }

    public boolean isInCheck(Board board, PieceColor color) {
        return attackDetector.isInCheck(board, color);
    }

    public boolean hasLegalMoves(Board board, List<Move> history, PieceColor color) {
        for (Position from : board) {
            if (!board.hasPieceOf(from, color)) {
                continue;
            }
            for (Position to : board) {
                if (isValidMove(board, history, from, to, color)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean exposesOwnKing(Board board, Position from, Position to, PieceColor color) {
        Board next = board.copy();
        next.movePiece(from, to);
        return attackDetector.isInCheck(next, color);
    }
}
