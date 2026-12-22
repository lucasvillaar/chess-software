package es.ulpgc.is2.chess.frontend.application.service;

import es.ulpgc.is2.chess.frontend.application.model.ClientRoomState;
import es.ulpgc.is2.chess.frontend.application.model.GameReplay;
import es.ulpgc.is2.chess.frontend.application.port.in.BrowseGamesUseCase;
import es.ulpgc.is2.chess.frontend.application.port.out.ChessServerGateway;

import java.util.List;
import java.util.Objects;

public class BrowseGamesService implements BrowseGamesUseCase {
    private final ChessServerGateway gateway;

    public BrowseGamesService(ChessServerGateway gateway) {
        this.gateway = Objects.requireNonNull(gateway, "ChessServerGateway cannot be null");
    }

    @Override
    public List<ClientRoomState> listRooms() {
        return gateway.listRooms();
    }

    @Override
    public GameReplay openReplay(String roomId) {
        return new GameReplay(gateway.getHistory(roomId));
    }
}
