package es.ulpgc.is2.chess.backend.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Compares the number of legal move sequences with the published perft values. */
class PerftTest {
    private final MoveValidator validator = new MoveValidator();

    @Test
    void shouldMatchKnownCountsFromTheInitialPosition() {
        assertEquals(20, perft(Board.createInitialBoard(), List.of(), PieceColor.WHITE, 1));
        assertEquals(400, perft(Board.createInitialBoard(), List.of(), PieceColor.WHITE, 2));
        assertEquals(8902, perft(Board.createInitialBoard(), List.of(), PieceColor.WHITE, 3));
    }

    @Test
    void shouldMatchKnownCountsFromAPositionWithCastlingAndPins() {
        // Posición "Kiwipete"
        Board board = boardFrom("r...k..r", "p.ppqpb.", "bn..pnp.", "...PN...",
                ".p..P...", "..N..Q.p", "PPPBBPPP", "R...K..R");
        assertEquals(48, perft(board, List.of(), PieceColor.WHITE, 1));
        // El valor publicado es 2039: incluye una captura al paso, regla que no se implementa
        assertEquals(2038, perft(board, List.of(), PieceColor.WHITE, 2));
    }

    private long perft(Board board, List<Move> history, PieceColor color, int depth) {
        if (depth == 0) {
            return 1;
        }
        long count = 0;
        for (Position from : board) {
            for (Position to : board) {
                if (validator.isValidMove(board, history, from, to, color)) {
                    Move move = Move.of(from, to, board.pieceAt(from).orElseThrow(), null, null);
                    Board next = board.copy();
                    next.apply(move);
                    List<Move> nextHistory = new ArrayList<>(history);
                    nextHistory.add(move);
                    count += perft(next, nextHistory, color.opposite(), depth - 1);
                }
            }
        }
        return count;
    }

    private static Board boardFrom(String... rows) {
        Board board = Board.createEmptyBoard();
        for (Position position : board) {
            char symbol = rows[position.row()].charAt(position.col());
            if (symbol != '.') {
                PieceColor color = Character.isUpperCase(symbol) ? PieceColor.WHITE : PieceColor.BLACK;
                board.setPiece(position, new Piece(PieceType.fromSymbol(String.valueOf(symbol)), color));
            }
        }
        return board;
    }
}
