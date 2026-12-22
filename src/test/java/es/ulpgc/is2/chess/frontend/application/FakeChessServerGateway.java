package es.ulpgc.is2.chess.frontend.application;

import es.ulpgc.is2.chess.frontend.application.model.*;
import es.ulpgc.is2.chess.frontend.application.port.out.ChessServerGateway;

import java.util.List;

/** Test double: answers with the state prepared by the test, without network. */
class FakeChessServerGateway implements ChessServerGateway {
    ClientRoomState nextState = room("r1", "WAITING_FOR_PLAYER");
    String lastRequest = "";

    static ClientRoomState room(String id, String status, ClientMove... moves) {
        String[][] board = new String[8][8];
        for (String[] row : board) {
            java.util.Arrays.fill(row, "");
        }
        board[1][0] = "wP"; // a7
        board[4][4] = "wP"; // e4
        return new ClientRoomState(id, "ABC234", "Ana", "Luis", status, "WHITE",
                false, null, null, board, List.of(moves));
    }

    @Override
    public ClientPlayerSession createRoom(String username) {
        lastRequest = "create " + username;
        return new ClientPlayerSession("p1", username, "WHITE", nextState);
    }

    @Override
    public ClientPlayerSession joinRoom(String inviteCode, String username) {
        lastRequest = "join " + inviteCode + " " + username;
        return new ClientPlayerSession("p2", username, "BLACK", nextState);
    }

    @Override
    public ClientRoomState sendMove(String roomId, String playerId, String from, String to, String promotion) {
        lastRequest = String.join(" ", "move", roomId, playerId, from, to, String.valueOf(promotion));
        return nextState;
    }

    @Override
    public ClientRoomState resign(String roomId, String playerId) {
        lastRequest = "resign " + roomId + " " + playerId;
        return nextState;
    }

    @Override
    public ClientRoomState getRoomState(String roomId) { return nextState; }

    @Override
    public List<ClientRoomState> listRooms() { return List.of(nextState); }

    @Override
    public ClientGameHistory getHistory(String roomId) {
        List<String[][]> positions = java.util.stream.IntStream.rangeClosed(0, nextState.moves().size())
                .mapToObj(i -> new String[8][8]).toList();
        return new ClientGameHistory(nextState, "2026-01-01T00:00:00Z", positions);
    }
}
