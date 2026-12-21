package es.ulpgc.is2.chess.backend.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MoveValidatorTest {
    private final MoveValidator validator = new MoveValidator();

    @Test
    void shouldDetectCheckOnlyWhenPathToKingIsClear() {
        Board board = boardWith("e1 wK", "e8 bR");
        assertTrue(validator.isInCheck(board, PieceColor.WHITE));

        put(board, "e4 wP");
        assertFalse(validator.isInCheck(board, PieceColor.WHITE));
    }

    @Test
    void shouldRejectMovingAPinnedPiece() {
        Board board = boardWith("e1 wK", "e2 wB", "e8 bR", "a8 bK");
        assertFalse(isValid(board, "e2", "d3", PieceColor.WHITE));
    }

    @Test
    void shouldOnlyAcceptMovesThatResolveTheCheck() {
        Board board = boardWith("e1 wK", "e8 bR", "a8 bK", "a4 wR", "h1 wN");
        assertTrue(isValid(board, "a4", "e4", PieceColor.WHITE));
        assertTrue(isValid(board, "e1", "d1", PieceColor.WHITE));
        assertFalse(isValid(board, "e1", "e2", PieceColor.WHITE));
        assertFalse(isValid(board, "h1", "f2", PieceColor.WHITE));
    }

    @Test
    void shouldNotLetPawnsCaptureForwardNorJumpOverPieces() {
        Board board = boardWith("e2 wP", "e3 bN", "a1 wK", "h8 bK");
        assertFalse(isValid(board, "e2", "e3", PieceColor.WHITE));
        assertFalse(isValid(board, "e2", "e4", PieceColor.WHITE));
        assertFalse(isValid(board, "e2", "d3", PieceColor.WHITE));
    }

    private boolean isValid(Board board, String from, String to, PieceColor color) {
        return validator.isValidMove(board, List.of(), Position.fromAlgebraic(from), Position.fromAlgebraic(to), color);
    }

    private static Board boardWith(String... placements) {
        Board board = Board.createEmptyBoard();
        for (String placement : placements) {
            put(board, placement);
        }
        return board;
    }

    private static void put(Board board, String placement) {
        PieceColor color = placement.charAt(3) == 'w' ? PieceColor.WHITE : PieceColor.BLACK;
        PieceType type = List.of(PieceType.values()).stream()
                .filter(t -> t.symbol().equals(placement.substring(4)))
                .findFirst().orElseThrow();
        board.setPiece(Position.fromAlgebraic(placement.substring(0, 2)), new Piece(type, color));
    }
}
