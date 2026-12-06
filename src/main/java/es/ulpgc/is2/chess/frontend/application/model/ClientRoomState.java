package es.ulpgc.is2.chess.frontend.application.model;

import java.util.List;

public record ClientRoomState(
        String roomId,
        String inviteCode,
        String whitePlayer,
        String blackPlayer,
        String status,
        String currentTurn,
        String winner,
        String[][] board,
        List<ClientMove> moves
) {}