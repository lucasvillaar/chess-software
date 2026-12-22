package es.ulpgc.is2.chess.frontend.application.model;

public record ClientPlayerSession(
        String playerId,
        String username,
        String assignedColor,
        ClientRoomState room
) {
    public boolean playsBlack() {
        return "BLACK".equals(assignedColor);
    }

    public boolean isMyTurn() {
        return assignedColor.equals(room.currentTurn());
    }

    public ClientPlayerSession withRoom(ClientRoomState updatedRoom) {
        return new ClientPlayerSession(playerId, username, assignedColor, updatedRoom);
    }
}
