package es.ulpgc.is2.chess.frontend.application.port.in;

import es.ulpgc.is2.chess.frontend.application.model.ClientRoomState;
import es.ulpgc.is2.chess.frontend.application.model.GameReplay;

import java.util.List;

public interface BrowseGamesUseCase {
    List<ClientRoomState> listRooms();
    GameReplay openReplay(String roomId);
}
