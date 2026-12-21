package es.ulpgc.is2.chess.backend.application.dto;

import es.ulpgc.is2.chess.backend.domain.Board;
import es.ulpgc.is2.chess.backend.domain.Room;

import java.util.List;

/** Positions hold the initial board followed by the board after each move. */
public record GameHistoryDto(
        RoomStateDto room,
        String createdAt,
        List<String[][]> positions
) {
    public static GameHistoryDto fromDomain(Room room) {
        return new GameHistoryDto(
                RoomStateDto.fromDomain(room),
                room.game().createdAt().toString(),
                room.game().replay().stream().map(Board::toCodeMatrix).toList()
        );
    }
}
