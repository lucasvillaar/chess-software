package es.ulpgc.is2.chess.frontend.application;

import es.ulpgc.is2.chess.frontend.application.model.ClientMove;
import es.ulpgc.is2.chess.frontend.application.service.PlayGameService;
import org.junit.jupiter.api.Test;

import static es.ulpgc.is2.chess.frontend.application.FakeChessServerGateway.room;
import static org.junit.jupiter.api.Assertions.*;

class PlayGameServiceTest {
    private static final ClientMove MOVE = new ClientMove("e2", "e4", "wP", null, null);

    private final FakeChessServerGateway gateway = new FakeChessServerGateway();
    private final PlayGameService service = new PlayGameService(gateway);

    @Test
    void shouldSendMovesOnBehalfOfTheCurrentSession() {
        service.createRoom("  Ana ");
        assertEquals("create Ana", gateway.lastRequest);

        gateway.nextState = room("r1", "IN_PROGRESS", MOVE);
        var session = service.move("e2", "e4", null).orElseThrow();

        assertEquals("move r1 p1 e2 e4 null", gateway.lastRequest);
        assertEquals(1, session.room().moves().size());
    }

    @Test
    void shouldValidateDataBeforeContactingTheServer() {
        assertThrows(IllegalArgumentException.class, () -> service.createRoom(" "));
        assertThrows(IllegalArgumentException.class, () -> service.joinRoom("", "Luis"));
        assertEquals("", gateway.lastRequest);
    }

    @Test
    void shouldIgnoreOutdatedResponses() {
        gateway.nextState = room("r1", "IN_PROGRESS", MOVE);
        service.createRoom("Ana");

        gateway.nextState = room("r1", "IN_PROGRESS");
        assertEquals(1, service.refresh().orElseThrow().room().moves().size());
    }

    @Test
    void shouldAskForPromotionOnlyWhenAnOwnPawnReachesTheLastRank() {
        gateway.nextState = room("r1", "IN_PROGRESS");
        service.createRoom("Ana");

        assertTrue(service.requiresPromotion("a7", "a8"));
        assertFalse(service.requiresPromotion("e4", "e5"));
        assertFalse(service.requiresPromotion("h7", "h8"));
    }

    @Test
    void shouldDoNothingAfterLeavingTheRoom() {
        service.createRoom("Ana");
        service.leave();

        assertTrue(service.refresh().isEmpty());
        assertTrue(service.move("e2", "e4", null).isEmpty());
    }
}
