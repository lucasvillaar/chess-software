package es.ulpgc.is2.chess.backend.application;

import es.ulpgc.is2.chess.backend.application.dto.PlayerSessionDto;
import es.ulpgc.is2.chess.backend.application.dto.RoomStateDto;
import es.ulpgc.is2.chess.backend.application.service.ChessRoomService;
import es.ulpgc.is2.chess.backend.domain.DomainException;
import es.ulpgc.is2.chess.backend.domain.GameStatus;
import es.ulpgc.is2.chess.backend.infrastructure.persistence.InMemoryRoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ChessRoomServiceTest {

    private ChessRoomService service;

    @BeforeEach
    void setUp() {
        // Inyectamos el adaptador en memoria sin modificar el caso de uso
        service = new ChessRoomService(new InMemoryRoomRepository());
    }

    @Test
    void shouldCreateJoinPlayAndRetrieveHistoryThroughUseCases() {
        PlayerSessionDto hostSession = service.createRoom("Carlos");
        String code = hostSession.room().inviteCode();
        String roomId = hostSession.room().roomId();

        PlayerSessionDto guestSession = service.joinRoomByCode(code, "Elena");
        assertEquals(GameStatus.IN_PROGRESS.name(), guestSession.room().status());

        RoomStateDto afterFirstMove = service.makeMove(roomId, hostSession.playerId(), "e2", "e4", null);
        assertEquals(1, afterFirstMove.moves().size());
        assertEquals("e2", afterFirstMove.moves().getFirst().from());
        assertEquals("e4", afterFirstMove.moves().getFirst().to());

        RoomStateDto queried = service.getRoomState(roomId);
        assertEquals("BLACK", queried.currentTurn());
        assertEquals(1, service.listAllRooms().size());
    }

    @Test
    void shouldThrowDomainExceptionWhenJoiningWithUnknownCode() {
        assertThrows(DomainException.class, () -> service.joinRoomByCode("ZZZZZZ", "Elena"));
    }

    @Test
    void shouldExposeCheckAndResultInTheRoomState() {
        PlayerSessionDto white = service.createRoom("Carlos");
        PlayerSessionDto black = service.joinRoomByCode(white.room().inviteCode(), "Elena");
        String roomId = white.room().roomId();

        service.makeMove(roomId, white.playerId(), "f2", "f3", null);
        service.makeMove(roomId, black.playerId(), "e7", "e5", null);
        service.makeMove(roomId, white.playerId(), "g2", "g4", null);
        RoomStateDto mate = service.makeMove(roomId, black.playerId(), "d8", "h4", null);

        assertTrue(mate.check());
        assertEquals("CHECKMATE", mate.result());
    }

    @Test
    void shouldGiveVictoryToTheOpponentWhenAPlayerResigns() {
        PlayerSessionDto white = service.createRoom("Carlos");
        String roomId = white.room().roomId();
        assertThrows(DomainException.class, () -> service.resign(roomId, white.playerId()));

        service.joinRoomByCode(white.room().inviteCode(), "Elena");
        RoomStateDto finished = service.resign(roomId, white.playerId());

        assertEquals("RESIGNATION", finished.result());
        assertEquals("Elena (BLACK)", finished.winner());
    }

    @Test
    void shouldReplayTheRecordedGameMoveByMove() {
        PlayerSessionDto white = service.createRoom("Carlos");
        service.joinRoomByCode(white.room().inviteCode(), "Elena");
        service.makeMove(white.room().roomId(), white.playerId(), "e2", "e4", null);

        var history = service.getHistory(white.room().roomId());

        assertEquals(2, history.positions().size());
        assertEquals("wP", history.positions().getFirst()[6][4]);
        assertEquals("", history.positions().getLast()[6][4]);
        assertEquals("wP", history.positions().getLast()[4][4]);
    }

    @Test
    void shouldLetOnlyOneGuestJoinWhenSeveralTryAtOnce() {
        String code = service.createRoom("Carlos").room().inviteCode();
        AtomicInteger joined = new AtomicInteger();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 50; i++) {
                String guest = "Guest" + i;
                executor.submit(() -> {
                    service.joinRoomByCode(code, guest);
                    joined.incrementAndGet();
                });
            }
        }

        assertEquals(1, joined.get());
    }
}
