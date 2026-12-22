package es.ulpgc.is2.chess.frontend.infrastructure.ui;

import es.ulpgc.is2.chess.frontend.application.model.ClientMove;
import es.ulpgc.is2.chess.frontend.application.model.ClientRoomState;

final class GameTexts {
    private GameTexts() {
    }

    static String move(int number, ClientMove move) {
        String capture = move.capturedPiece() != null ? " x" + move.capturedPiece() : "";
        String promotion = move.promotion() != null ? " =" + move.promotion() : "";
        return String.format("%d. %s: %s -> %s%s%s", number, move.piece(), move.from(), move.to(), capture, promotion);
    }

    static String color(String color) {
        return "BLACK".equals(color) ? "Negras" : "Blancas";
    }

    static String status(ClientRoomState room) {
        if (room.isWaiting()) {
            return "Esperando rival";
        }
        return room.isFinished() ? result(room) : "En juego — " + color(room.currentTurn());
    }

    static String result(ClientRoomState room) {
        return switch (String.valueOf(room.result())) {
            case "CHECKMATE" -> "Jaque mate — Gana " + winner(room);
            case "RESIGNATION" -> "Abandono — Gana " + winner(room);
            case "STALEMATE" -> "Tablas por ahogado";
            default -> "Partida terminada";
        };
    }

    private static String winner(ClientRoomState room) {
        return room.winner().replace("(WHITE)", "(Blancas)").replace("(BLACK)", "(Negras)");
    }
}
