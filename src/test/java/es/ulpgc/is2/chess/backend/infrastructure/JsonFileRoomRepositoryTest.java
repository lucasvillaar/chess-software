package es.ulpgc.is2.chess.backend.infrastructure;

import es.ulpgc.is2.chess.backend.application.dto.PlayerSessionDto;
import es.ulpgc.is2.chess.backend.application.dto.RoomStateDto;
import es.ulpgc.is2.chess.backend.application.service.ChessRoomService;
import es.ulpgc.is2.chess.backend.domain.DomainException;
import es.ulpgc.is2.chess.backend.infrastructure.persistence.JsonFileRoomRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class JsonFileRoomRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldPersistRoomsAndGameStateAcrossRepositoryRestarts() {
        Path storageFile = tempDir.resolve("rooms-test.json");

        // Primera sesión del servidor: crear sala, unirse y mover
        ChessRoomService firstServerInstance = new ChessRoomService(new JsonFileRoomRepository(storageFile));
        PlayerSessionDto host = firstServerInstance.createRoom("Laura");
        PlayerSessionDto guest = firstServerInstance.joinRoomByCode(host.room().inviteCode(), "Marcos");
        firstServerInstance.makeMove(host.room().roomId(), host.playerId(), "e2", "e4", null);
        firstServerInstance.makeMove(host.room().roomId(), guest.playerId(), "c7", "c5", null);

        // Segunda sesión del servidor: nuevo repositorio leyendo el mismo archivo JSON
        ChessRoomService restartedServerInstance = new ChessRoomService(new JsonFileRoomRepository(storageFile));
        RoomStateDto restoredRoom = restartedServerInstance.getRoomState(host.room().roomId());

        assertEquals(host.room().inviteCode(), restoredRoom.inviteCode());
        assertEquals("Laura", restoredRoom.whitePlayer());
        assertEquals("Marcos", restoredRoom.blackPlayer());
        assertEquals("WHITE", restoredRoom.currentTurn());
        assertEquals(2, restoredRoom.moves().size());
        assertEquals("c5", restoredRoom.moves().get(1).to());
    }

    @Test
    void shouldRestoreResultAndCastlingRightsAfterRestart() {
        Path storageFile = tempDir.resolve("rooms-rights.json");
        ChessRoomService first = new ChessRoomService(new JsonFileRoomRepository(storageFile));
        PlayerSessionDto white = first.createRoom("Laura");
        PlayerSessionDto black = first.joinRoomByCode(white.room().inviteCode(), "Marcos");
        String roomId = white.room().roomId();
        play(first, roomId, white, black, "e2e4", "e7e5", "g1f3", "g8f6", "f1e2", "f8e7", "e1f1", "a7a6", "f1e1", "a6a5");

        ChessRoomService second = new ChessRoomService(new JsonFileRoomRepository(storageFile));
        assertThrows(DomainException.class, () -> second.makeMove(roomId, white.playerId(), "e1", "g1", null));
        second.resign(roomId, black.playerId());

        ChessRoomService third = new ChessRoomService(new JsonFileRoomRepository(storageFile));
        assertEquals("RESIGNATION", third.getRoomState(roomId).result());
        assertEquals(11, third.getHistory(roomId).positions().size());
    }

    private void play(ChessRoomService service, String roomId, PlayerSessionDto white, PlayerSessionDto black, String... moves) {
        for (int i = 0; i < moves.length; i++) {
            String playerId = (i % 2 == 0 ? white : black).playerId();
            service.makeMove(roomId, playerId, moves[i].substring(0, 2), moves[i].substring(2), null);
        }
    }
}
