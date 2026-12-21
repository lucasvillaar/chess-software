package es.ulpgc.is2.chess.backend.application.dto;

import es.ulpgc.is2.chess.backend.domain.Room;
import java.util.List;

public record RoomStateDto(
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
        List<MoveDto> moves
) {
    public static RoomStateDto fromDomain(Room room) {
        return new RoomStateDto(
                room.id(),
                room.inviteCode(),
                room.whitePlayer().username(),
                room.blackPlayer().map(u -> u.username()).orElse(null),
                room.game().status().name(),
                room.game().currentTurn().name(),
                room.game().isCheck(),
                room.game().result() != null ? room.game().result().name() : null,
                room.game().winner(),
                room.game().board().toCodeMatrix(),
                room.game().moves().stream().map(MoveDto::fromDomain).toList()
        );
    }
}