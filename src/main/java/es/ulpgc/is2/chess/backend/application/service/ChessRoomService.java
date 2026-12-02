package es.ulpgc.is2.chess.backend.application.service;

import es.ulpgc.is2.chess.backend.application.dto.PlayerSessionDto;
import es.ulpgc.is2.chess.backend.application.dto.RoomStateDto;
import es.ulpgc.is2.chess.backend.domain.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ChessRoomService {
    // Diseño inicial acoplado: el servicio almacena directamente las salas en memoria
    private final Map<String, Room> roomsById = new ConcurrentHashMap<>();

    public PlayerSessionDto createRoom(String hostUsername) {
        User host = User.create(hostUsername);
        Room room = Room.createWithHost(host);
        roomsById.put(room.id(), room);
        return new PlayerSessionDto(host.id(), host.username(), PieceColor.WHITE.name(), RoomStateDto.fromDomain(room));
    }

    public PlayerSessionDto joinRoomByCode(String inviteCode, String guestUsername) {
        if (inviteCode == null || inviteCode.isBlank()) {
            throw new DomainException("Invite code is required");
        }
        Room room = roomsById.values().stream()
                .filter(r -> r.inviteCode().equalsIgnoreCase(inviteCode.trim()))
                .findFirst()
                .orElseThrow(() -> new DomainException("Room not found for code: " + inviteCode));

        User guest = User.create(guestUsername);
        room.join(guest);
        return new PlayerSessionDto(guest.id(), guest.username(), PieceColor.BLACK.name(), RoomStateDto.fromDomain(room));
    }

    public RoomStateDto makeMove(String roomId, String playerId, String fromAlgebraic, String toAlgebraic) {
        Room room = findRoomOrThrow(roomId);
        Position from = Position.fromAlgebraic(fromAlgebraic);
        Position to = Position.fromAlgebraic(toAlgebraic);
        room.playMove(playerId, from, to);
        return RoomStateDto.fromDomain(room);
    }

    public RoomStateDto getRoomState(String roomId) {
        return RoomStateDto.fromDomain(findRoomOrThrow(roomId));
    }

    public List<RoomStateDto> listAllRooms() {
        return roomsById.values().stream()
                .map(RoomStateDto::fromDomain)
                .toList();
    }

    private Room findRoomOrThrow(String roomId) {
        Room room = roomsById.get(roomId);
        if (room == null) {
            throw new DomainException("Room not found: " + roomId);
        }
        return room;
    }
}