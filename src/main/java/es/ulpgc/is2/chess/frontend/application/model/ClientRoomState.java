package es.ulpgc.is2.chess.frontend.application.model;

import java.util.List;

public record ClientRoomState(
        String roomId,
        String inviteCode,
        String whitePlayer,
        String blackPlayer,
        String status,
        String currentTurn,
        boolean check,
        String result,
        String winner,
        String[][] board,
        List<ClientMove> moves
) {
    public boolean isWaiting() {
        return "WAITING_FOR_PLAYER".equals(status);
    }

    public boolean isFinished() {
        return "FINISHED".equals(status);
    }
}
