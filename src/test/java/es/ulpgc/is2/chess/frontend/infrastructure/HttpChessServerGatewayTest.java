package es.ulpgc.is2.chess.frontend.infrastructure;

import es.ulpgc.is2.chess.backend.application.service.ChessRoomService;
import es.ulpgc.is2.chess.backend.infrastructure.persistence.InMemoryRoomRepository;
import es.ulpgc.is2.chess.backend.infrastructure.web.ChessHttpServer;
import es.ulpgc.is2.chess.frontend.application.model.ClientPlayerSession;
import es.ulpgc.is2.chess.frontend.application.model.ClientRoomState;
import es.ulpgc.is2.chess.frontend.application.port.out.ChessServerException;
import es.ulpgc.is2.chess.frontend.infrastructure.http.HttpChessServerGateway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

/** Checks that both sides of the HTTP contract understand each other. */
class HttpChessServerGatewayTest {
    private ChessHttpServer server;
    private HttpChessServerGateway gateway;

    @BeforeEach
    void setUp() throws IOException {
        ChessRoomService service = new ChessRoomService(new InMemoryRoomRepository());
        server = new ChessHttpServer(service, service, service);
        gateway = new HttpChessServerGateway("http://localhost:" + server.start(0) + "/");
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    @Test
    void shouldConnectTwoPlayersAndRecordTheirGame() {
        ClientPlayerSession white = gateway.createRoom("Ana");
        ClientPlayerSession black = gateway.joinRoom(white.room().inviteCode(), "Luis");
        String roomId = white.room().roomId();

        gateway.sendMove(roomId, white.playerId(), "e2", "e4", null);
        gateway.sendMove(roomId, black.playerId(), "e7", "e5", null);
        ClientRoomState finished = gateway.resign(roomId, black.playerId());

        assertTrue(finished.isFinished());
        assertEquals("RESIGNATION", finished.result());
        assertEquals(3, gateway.getHistory(roomId).positions().size());
        assertEquals(1, gateway.listRooms().size());
    }

    @Test
    void shouldTranslateServerErrors() {
        ClientPlayerSession white = gateway.createRoom("Ana");
        gateway.joinRoom(white.room().inviteCode(), "Luis");

        ChessServerException error = assertThrows(ChessServerException.class, () ->
                gateway.sendMove(white.room().roomId(), white.playerId(), "e2", "e5", null));
        assertEquals("Invalid move from e2 to e5", error.getMessage());
    }

    @Test
    void shouldReportAnUnreachableServer() {
        server.stop();
        assertThrows(ChessServerException.class, () -> gateway.listRooms());
    }
}
