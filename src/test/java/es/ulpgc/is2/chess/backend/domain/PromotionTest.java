package es.ulpgc.is2.chess.backend.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PromotionTest {
    private final GameScript script = new GameScript();
    private String whiteId;

    @BeforeEach
    void bringAWhitePawnToTheSeventhRank() {
        script.play("a2a4", "b7b5", "a4b5", "a7a6", "b5a6", "h7h6", "a6a7", "h6h5", "h2h3", "b8c6", "h3h4", "c8b7");
        whiteId = script.room().whitePlayer().id();
    }

    @Test
    void shouldPromoteToQueenByDefault() {
        script.play("g2g3", "d8b8", "a7b8");
        assertEquals("wQ", script.pieceAt("b8"));
        assertEquals(PieceType.QUEEN, script.game().moves().getLast().promotion());
    }

    @Test
    void shouldPromoteToTheRequestedPieceAndRejectAKing() {
        script.play("g2g3", "d8b8");
        Position from = Position.fromAlgebraic("a7");
        Position to = Position.fromAlgebraic("b8");

        assertThrows(DomainException.class, () -> script.room().playMove(whiteId, from, to, PieceType.KING));
        script.room().playMove(whiteId, from, to, PieceType.KNIGHT);
        assertEquals("wN", script.pieceAt("b8"));
    }
}
