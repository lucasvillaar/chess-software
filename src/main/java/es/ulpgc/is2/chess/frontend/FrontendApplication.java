package es.ulpgc.is2.chess.frontend;

import es.ulpgc.is2.chess.frontend.application.port.out.ChessServerGateway;
import es.ulpgc.is2.chess.frontend.application.service.BrowseGamesService;
import es.ulpgc.is2.chess.frontend.application.service.PlayGameService;
import es.ulpgc.is2.chess.frontend.infrastructure.http.HttpChessServerGateway;
import es.ulpgc.is2.chess.frontend.infrastructure.ui.ChessFrame;

import javax.swing.*;

public class FrontendApplication {
    public static final String DEFAULT_SERVER_URL = "http://localhost:8080";

    public static void main(String[] args) {
        String serverUrl = args.length > 0 ? args[0] : DEFAULT_SERVER_URL;

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            ChessServerGateway gateway = new HttpChessServerGateway(serverUrl);
            ChessFrame frame = new ChessFrame(new PlayGameService(gateway), new BrowseGamesService(gateway));
            frame.setVisible(true);
        });
    }
}