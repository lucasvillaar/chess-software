package es.ulpgc.is2.chess.frontend.application;

import es.ulpgc.is2.chess.frontend.application.model.ClientMove;
import es.ulpgc.is2.chess.frontend.application.model.GameReplay;
import es.ulpgc.is2.chess.frontend.application.service.BrowseGamesService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameReplayTest {

    @Test
    void shouldNavigateWithoutLeavingTheRecordedPositions() {
        ClientMove first = new ClientMove("e2", "e4", "wP", null, null);
        ClientMove second = new ClientMove("e7", "e5", "bP", null, null);
        FakeChessServerGateway gateway = new FakeChessServerGateway();
        gateway.nextState = FakeChessServerGateway.room("r1", "FINISHED", first, second);
        GameReplay replay = new BrowseGamesService(gateway).openReplay("r1");

        replay.previous();
        assertTrue(replay.isAtStart());
        assertTrue(replay.lastMove().isEmpty());

        replay.next();
        assertEquals(first, replay.lastMove().orElseThrow());

        replay.last();
        replay.next();
        assertTrue(replay.isAtEnd());
        assertEquals(second, replay.lastMove().orElseThrow());
    }
}
