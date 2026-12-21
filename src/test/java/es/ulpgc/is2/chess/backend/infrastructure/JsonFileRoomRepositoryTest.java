package es.ulpgc.is2.chess.backend.infrastructure;

import es.ulpgc.is2.chess.backend.application.dto.PlayerSessionDto;
import es.ulpgc.is2.chess.backend.application.dto.RoomStateDto;
import es.ulpgc.is2.chess.backend.application.service.ChessRoomService;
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
}