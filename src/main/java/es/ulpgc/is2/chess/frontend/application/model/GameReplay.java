package es.ulpgc.is2.chess.frontend.application.model;

import java.util.Optional;

/** Cursor over the positions of a recorded game. Position 0 is the initial board. */
public class GameReplay {
    private final ClientGameHistory history;
    private int index = 0;

    public GameReplay(ClientGameHistory history) {
        if (history.positions().isEmpty()) {
            throw new IllegalArgumentException("A game history must contain the initial position");
        }
        this.history = history;
    }

    public void goTo(int position) {
        index = Math.clamp(position, 0, lastIndex());
    }

    public void next() { goTo(index + 1); }
    public void previous() { goTo(index - 1); }
    public void first() { goTo(0); }
    public void last() { goTo(lastIndex()); }

    public boolean isAtStart() { return index == 0; }
    public boolean isAtEnd() { return index == lastIndex(); }

    public int index() { return index; }
    public int lastIndex() { return history.positions().size() - 1; }
    public String[][] board() { return history.positions().get(index); }
    public ClientRoomState room() { return history.room(); }
    public String createdAt() { return history.createdAt(); }

    public Optional<ClientMove> lastMove() {
        return isAtStart() ? Optional.empty() : Optional.of(history.room().moves().get(index - 1));
    }
}
