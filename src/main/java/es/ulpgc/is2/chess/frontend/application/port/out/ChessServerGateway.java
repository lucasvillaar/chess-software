package es.ulpgc.is2.chess.frontend.application.port.out;

import es.ulpgc.is2.chess.frontend.application.model.ClientPlayerSession;
import es.ulpgc.is2.chess.frontend.application.model.ClientRoomState;

import java.util.List;

public interface ChessServerGateway {
    ClientPlayerSession createRoom(String username);
    ClientPlayerSession joinRoom(String inviteCode, String username);
    ClientRoomState getRoomState(String roomId);
    ClientRoomState sendMove(String roomId, String playerId, String from, String to);
    List<ClientRoomState> listRooms();
}