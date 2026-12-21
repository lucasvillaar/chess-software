package es.ulpgc.is2.chess.backend.domain;

import java.util.List;

/**
 * Describes one way in which a piece may travel. Rules ignore whether the
 * move exposes the own king: that condition is common to all of them and is
 * verified by {@link MoveValidator}.
 */
interface MoveRule {
    boolean allows(Board board, List<Move> history, Position from, Position to, PieceColor color);
}
