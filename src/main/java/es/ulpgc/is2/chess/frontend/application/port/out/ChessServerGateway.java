package es.ulpgc.is2.chess.frontend.application.port.out;

import es.ulpgc.is2.chess.frontend.application.model.ClientGameHistory;
import es.ulpgc.is2.chess.frontend.application.model.ClientPlayerSession;
import es.ulpgc.is2.chess.frontend.application.model.ClientRoomState;

import java.util.List;

/** Every operation throws {@link ChessServerException} when it cannot be completed. */
public interface ChessServerGateway {
    ClientPlayerSession createRoom(String username);
    ClientPlayerSession joinRoom(String inviteCode, String username);
    ClientRoomState getRoomState(String roomId);
    /** The promotion is a piece symbol (Q, R, B, N) or null when it does not apply. */
    ClientRoomState sendMove(String roomId, String playerId, String from, String to, String promotion);
    ClientRoomState resign(String roomId, String playerId);
    List<ClientRoomState> listRooms();
    ClientGameHistory getHistory(String roomId);
}
