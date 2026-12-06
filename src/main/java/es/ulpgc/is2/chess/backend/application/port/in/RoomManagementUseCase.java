package es.ulpgc.is2.chess.backend.application.port.in;

import es.ulpgc.is2.chess.backend.application.dto.PlayerSessionDto;
import es.ulpgc.is2.chess.backend.application.dto.RoomStateDto;
import java.util.List;

public interface RoomManagementUseCase {
    PlayerSessionDto createRoom(String hostUsername);
    PlayerSessionDto joinRoomByCode(String inviteCode, String guestUsername);
    List<RoomStateDto> listAllRooms();
}