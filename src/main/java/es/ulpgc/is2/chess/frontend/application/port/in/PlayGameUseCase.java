package es.ulpgc.is2.chess.frontend.application.port.in;

import es.ulpgc.is2.chess.frontend.application.model.ClientPlayerSession;

import java.util.Optional;

/** Operations return the session as it stands afterwards, or empty when the player is in no room. */
public interface PlayGameUseCase {
    Optional<ClientPlayerSession> createRoom(String username);
    Optional<ClientPlayerSession> joinRoom(String inviteCode, String username);
    Optional<ClientPlayerSession> move(String from, String to, String promotion);
    Optional<ClientPlayerSession> resign();
    Optional<ClientPlayerSession> refresh();
    boolean requiresPromotion(String from, String to);
    void leave();
}
