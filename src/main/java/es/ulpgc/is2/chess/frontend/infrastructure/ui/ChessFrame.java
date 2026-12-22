package es.ulpgc.is2.chess.frontend.infrastructure.ui;

import es.ulpgc.is2.chess.frontend.application.model.ClientPlayerSession;
import es.ulpgc.is2.chess.frontend.application.port.in.BrowseGamesUseCase;
import es.ulpgc.is2.chess.frontend.application.port.in.PlayGameUseCase;

import javax.swing.*;
import java.awt.*;

public class ChessFrame extends JFrame {
    private static final String LOBBY = "LOBBY";
    private static final String GAME = "GAME";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel rootContainer = new JPanel(cardLayout);
    private final LobbyPanel lobbyPanel;
    private final GamePanel gamePanel;

    public ChessFrame(PlayGameUseCase game, BrowseGamesUseCase games) {
        super("Chess Software — ULPGC IS2");
        this.lobbyPanel = new LobbyPanel(game, games, this::showGame);
        this.gamePanel = new GamePanel(game, this::showLobby);

        rootContainer.add(lobbyPanel, LOBBY);
        rootContainer.add(gamePanel, GAME);
        add(rootContainer);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(860, 660));
        pack();
        setLocationRelativeTo(null);
        showLobby();
    }

    private void showLobby() {
        cardLayout.show(rootContainer, LOBBY);
        lobbyPanel.open();
    }

    private void showGame(ClientPlayerSession session) {
        gamePanel.open(session);
        cardLayout.show(rootContainer, GAME);
    }
}
