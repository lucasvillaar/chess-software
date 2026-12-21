package es.ulpgc.is2.chess.backend.domain;

/** Plays alternate moves written as "e2e4" on a room with two players. */
class GameScript {
    private final User white = User.create("Alice");
    private final User black = User.create("Bob");
    private final Room room = Room.createWithHost(white);

    GameScript() {
        room.join(black);
    }

    void play(String... moves) {
        for (String move : moves) {
            User player = game().currentTurn() == PieceColor.WHITE ? white : black;
            room.playMove(player.id(),
                    Position.fromAlgebraic(move.substring(0, 2)),
                    Position.fromAlgebraic(move.substring(2, 4)));
        }
    }

    String pieceAt(String square) {
        return game().board().pieceAt(Position.fromAlgebraic(square)).map(Piece::code).orElse("");
    }

    Game game() {
        return room.game();
    }

    Room room() {
        return room;
    }
}
