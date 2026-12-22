package es.ulpgc.is2.chess.frontend.application.service;

import es.ulpgc.is2.chess.frontend.application.model.ClientPlayerSession;
import es.ulpgc.is2.chess.frontend.application.model.ClientRoomState;
import es.ulpgc.is2.chess.frontend.application.port.in.PlayGameUseCase;
import es.ulpgc.is2.chess.frontend.application.port.out.ChessServerGateway;

import java.util.Objects;
import java.util.Optional;

/** Keeps the session of the local player. Safe to call from several threads. */
public class PlayGameService implements PlayGameUseCase {
    private final ChessServerGateway gateway;
    private ClientPlayerSession session;

    public PlayGameService(ChessServerGateway gateway) {
        this.gateway = Objects.requireNonNull(gateway, "ChessServerGateway cannot be null");
    }

    @Override
    public Optional<ClientPlayerSession> createRoom(String username) {
        return enter(gateway.createRoom(requireText(username, "Introduce un nombre de usuario.")));
    }

    @Override
    public Optional<ClientPlayerSession> joinRoom(String inviteCode, String username) {
        String name = requireText(username, "Introduce un nombre de usuario.");
        String code = requireText(inviteCode, "Introduce el código de la sala.");
        return enter(gateway.joinRoom(code, name));
    }

    @Override
    public Optional<ClientPlayerSession> move(String from, String to, String promotion) {
        return current().flatMap(s ->
                accept(gateway.sendMove(s.room().roomId(), s.playerId(), from, to, promotion)));
    }

    @Override
    public Optional<ClientPlayerSession> resign() {
        return current().flatMap(s -> accept(gateway.resign(s.room().roomId(), s.playerId())));
    }

    @Override
    public Optional<ClientPlayerSession> refresh() {
        return current().flatMap(s -> accept(gateway.getRoomState(s.room().roomId())));
    }

    @Override
    public boolean requiresPromotion(String from, String to) {
        return current().filter(ClientPlayerSession::isMyTurn).map(s -> {
            String pawn = s.playsBlack() ? "bP" : "wP";
            String ranks = s.playsBlack() ? "21" : "78";
            return pawn.equals(pieceAt(s.room(), from)) && ranks.equals("" + from.charAt(1) + to.charAt(1));
        }).orElse(false);
    }

    @Override
    public synchronized void leave() {
        session = null;
    }

    private synchronized Optional<ClientPlayerSession> current() {
        return Optional.ofNullable(session);
    }

    private synchronized Optional<ClientPlayerSession> enter(ClientPlayerSession newSession) {
        session = newSession;
        return current();
    }

    /** Responses may arrive out of order: those of another room or older than the known state are ignored. */
    private synchronized Optional<ClientPlayerSession> accept(ClientRoomState room) {
        if (session != null && session.room().roomId().equals(room.roomId()) && !isOlder(room, session.room())) {
            session = session.withRoom(room);
        }
        return current();
    }

    private static boolean isOlder(ClientRoomState candidate, ClientRoomState known) {
        return candidate.moves().size() < known.moves().size()
                || (known.isFinished() && !candidate.isFinished())
                || (!known.isWaiting() && candidate.isWaiting());
    }

    private static String pieceAt(ClientRoomState room, String square) {
        return room.board()[8 - (square.charAt(1) - '0')][square.charAt(0) - 'a'];
    }

    private static String requireText(String text, String message) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return text.trim();
    }
}
