package es.ulpgc.is2.chess.backend.application.dto;

public record PlayerSessionDto(
        String playerId,
        String username,
        String assignedColor,
        RoomStateDto room
) {}