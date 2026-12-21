package es.ulpgc.is2.chess.backend.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameEndTest {
    private final GameScript script = new GameScript();

    @Test
    void shouldFinishWithCheckmate() {
        script.play("f2f3", "e7e5", "g2g4", "d8h4");

        assertEquals(GameStatus.FINISHED, script.game().status());
        assertEquals(GameResult.CHECKMATE, script.game().result());
        assertEquals("Bob (BLACK)", script.game().winner());
        assertThrows(DomainException.class, () -> script.play("a2a3"));
    }

    @Test
    void shouldReportCheckWithoutFinishingTheGame() {
        script.play("e2e4", "f7f6", "d1h5");

        assertTrue(script.game().isCheck());
        assertEquals(GameStatus.IN_PROGRESS, script.game().status());
        assertNull(script.game().result());
    }

    @Test
    void shouldFinishInADrawWithStalemate() {
        // Ahogado más corto conocido (Sam Loyd)
        script.play("e2e3", "a7a5", "d1h5", "a8a6", "h5a5", "h7h5", "h2h4", "a6h6", "a5c7", "f7f6",
                "c7d7", "e8f7", "d7b7", "d8d3", "b7b8", "d3h7", "b8c8", "f7g6", "c8e6");

        assertEquals(GameResult.STALEMATE, script.game().result());
        assertNull(script.game().winner());
    }
}
