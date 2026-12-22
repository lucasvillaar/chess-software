package es.ulpgc.is2.chess.backend.application.service;

import es.ulpgc.is2.chess.backend.application.dto.GameHistoryDto;
import es.ulpgc.is2.chess.backend.application.dto.PlayerSessionDto;
import es.ulpgc.is2.chess.backend.application.dto.RoomStateDto;
import es.ulpgc.is2.chess.backend.application.port.in.GameHistoryUseCase;
import es.ulpgc.is2.chess.backend.application.port.in.GamePlayUseCase;
import es.ulpgc.is2.chess.backend.application.port.in.RoomManagementUseCase;
import es.ulpgc.is2.chess.backend.application.port.out.RoomRepository;
import es.ulpgc.is2.chess.backend.domain.*;

import java.util.List;
import java.util.Objects;

/**
 * Rooms are mutable and shared between requests, so every use case runs in
 * mutual exclusion: two guests cannot take the same seat and a room is never
 * read or persisted halfway through a move.
 */
public class ChessRoomService implements RoomManagementUseCase, GamePlayUseCase, GameHistoryUseCase {
    private final RoomRepository roomRepository;

    public ChessRoomService(RoomRepository roomRepository) {
        this.roomRepository = Objects.requireNonNull(roomRepository, "RoomRepository cannot be null");
    }

    @Override
    public synchronized PlayerSessionDto createRoom(String hostUsername) {
        User host = User.create(hostUsername);
        Room room = Room.createWithHost(host);
        roomRepository.save(room);
        return new PlayerSessionDto(host.id(), host.username(), PieceColor.WHITE.name(), RoomStateDto.fromDomain(room));
    }

    @Override
    public synchronized PlayerSessionDto joinRoomByCode(String inviteCode, String guestUsername) {
        if (inviteCode == null || inviteCode.isBlank()) {
            throw new DomainException("Invite code is required");
        }
        Room room = roomRepository.findByInviteCode(inviteCode.trim())
                .orElseThrow(() -> new RoomNotFoundException("Room not found for code: " + inviteCode));

        User guest = User.create(guestUsername);
        room.join(guest);
        roomRepository.save(room);
        return new PlayerSessionDto(guest.id(), guest.username(), PieceColor.BLACK.name(), RoomStateDto.fromDomain(room));
    }

    @Override
    public synchronized RoomStateDto makeMove(String roomId, String playerId, String fromAlgebraic, String toAlgebraic, String promotion) {
        Room room = findRoomOrThrow(roomId);
        Position from = Position.fromAlgebraic(fromAlgebraic);
        Position to = Position.fromAlgebraic(toAlgebraic);
        PieceType promotionType = promotion != null ? PieceType.fromSymbol(promotion) : null;
        room.playMove(playerId, from, to, promotionType);
        roomRepository.save(room);
        return RoomStateDto.fromDomain(room);
    }

    @Override
    public synchronized RoomStateDto resign(String roomId, String playerId) {
        Room room = findRoomOrThrow(roomId);
        room.resign(playerId);
        roomRepository.save(room);
        return RoomStateDto.fromDomain(room);
    }

    @Override
    public synchronized RoomStateDto getRoomState(String roomId) {
        return RoomStateDto.fromDomain(findRoomOrThrow(roomId));
    }

    @Override
    public synchronized GameHistoryDto getHistory(String roomId) {
        return GameHistoryDto.fromDomain(findRoomOrThrow(roomId));
    }

    @Override
    public synchronized List<RoomStateDto> listAllRooms() {
        return roomRepository.findAll().stream()
                .map(RoomStateDto::fromDomain)
                .toList();
    }

    private Room findRoomOrThrow(String roomId) {
        return roomRepository.findById(roomId)
                .orElseThrow(() -> new RoomNotFoundException("Room not found: " + roomId));
    }
}