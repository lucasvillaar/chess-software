package es.ulpgc.is2.chess.backend.application.port.in;

import es.ulpgc.is2.chess.backend.application.dto.RoomStateDto;

public interface GamePlayUseCase {
    RoomStateDto makeMove(String roomId, String playerId, String fromAlgebraic, String toAlgebraic, String promotion);
    RoomStateDto resign(String roomId, String playerId);
    RoomStateDto getRoomState(String roomId);
}