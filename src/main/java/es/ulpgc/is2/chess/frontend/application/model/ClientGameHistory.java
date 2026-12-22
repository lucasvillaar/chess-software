package es.ulpgc.is2.chess.frontend.application.model;

import java.util.List;

public record ClientGameHistory(
        ClientRoomState room,
        String createdAt,
        List<String[][]> positions
) {}
