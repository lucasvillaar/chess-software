package es.ulpgc.is2.chess.backend.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpecialMovesTest {
    private final GameScript script = new GameScript();

    @Test
    void shouldCastleOnBothSidesMovingTheRook() {
        script.play("e2e4", "d7d5", "g1f3", "c8g4", "f1e2", "b8c6", "a2a3", "d8d6", "e1g1", "e8c8");

        assertEquals("wK", script.pieceAt("g1"));
        assertEquals("wR", script.pieceAt("f1"));
        assertEquals("", script.pieceAt("h1"));
        assertEquals("bK", script.pieceAt("c8"));
        assertEquals("bR", script.pieceAt("d8"));
        assertEquals("", script.pieceAt("a8"));
    }

    @Test
    void shouldNotCastleAfterTheKingHasMoved() {
        script.play("e2e4", "e7e5", "g1f3", "g8f6", "f1e2", "f8e7", "e1f1", "a7a6", "f1e1", "a6a5");

        assertThrows(DomainException.class, () -> script.play("e1g1"));
    }

    @Test
    void shouldNotCastleThroughAnAttackedSquare() {
        script.play("e2e4", "b7b6", "g1f3", "c8a6", "g2g3", "a6f1");
        script.play("a2a3", "f1a6", "a3a4", "h7h6");

        assertThrows(DomainException.class, () -> script.play("e1g1"));
    }
}
