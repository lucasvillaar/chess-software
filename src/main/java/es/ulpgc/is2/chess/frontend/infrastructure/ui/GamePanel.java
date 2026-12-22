package es.ulpgc.is2.chess.frontend.infrastructure.ui;

import es.ulpgc.is2.chess.frontend.application.model.ClientMove;
import es.ulpgc.is2.chess.frontend.application.model.ClientPlayerSession;
import es.ulpgc.is2.chess.frontend.application.model.ClientRoomState;
import es.ulpgc.is2.chess.frontend.application.port.in.PlayGameUseCase;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;

class GamePanel extends JPanel {
    private static final int POLLING_MILLIS = 1500;
    private static final String[] PROMOTION_NAMES = {"Dama", "Torre", "Alfil", "Caballo"};
    private static final String[] PROMOTION_SYMBOLS = {"Q", "R", "B", "N"};
    private static final Color WAITING_COLOR = new Color(180, 110, 0);
    private static final Color ACTIVE_COLOR = new Color(0, 120, 40);
    private static final Color ERROR_COLOR = new Color(180, 30, 30);

    private final PlayGameUseCase game;
    private final Runnable onLeave;
    private final JLabel roomInfoLabel = new JLabel();
    private final JLabel statusLabel = new JLabel();
    private final DefaultListModel<String> movesModel = new DefaultListModel<>();
    private final JList<String> moveList = new JList<>(movesModel);
    private final JButton resignButton = new JButton("Abandonar partida");
    private final ChessBoardPanel boardPanel = new ChessBoardPanel(this::attemptMove);
    private final Timer pollingTimer = new Timer(POLLING_MILLIS, e -> refresh());

    GamePanel(PlayGameUseCase game, Runnable onLeave) {
        super(new BorderLayout(12, 12));
        this.game = game;
        this.onLeave = onLeave;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        add(buildTopBar(), BorderLayout.NORTH);
        add(buildBoardArea(), BorderLayout.CENTER);
        add(buildSidePanel(), BorderLayout.EAST);
    }

    void open(ClientPlayerSession session) {
        movesModel.clear();
        show(session);
        if (!session.room().isFinished()) {
            pollingTimer.start();
        }
    }

    private JPanel buildTopBar() {
        roomInfoLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        statusLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.add(roomInfoLabel, BorderLayout.WEST);
        topBar.add(statusLabel, BorderLayout.EAST);
        return topBar;
    }

    private JPanel buildBoardArea() {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.add(boardPanel);
        return wrapper;
    }

    private JPanel buildSidePanel() {
        moveList.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        resignButton.addActionListener(e -> confirmResignation());
        JButton leaveButton = new JButton("Volver al inicio");
        leaveButton.addActionListener(e -> leave());

        JPanel buttons = new JPanel(new GridLayout(2, 1, 0, 6));
        buttons.add(resignButton);
        buttons.add(leaveButton);

        JPanel side = new JPanel(new BorderLayout(6, 6));
        side.setPreferredSize(new Dimension(240, 0));
        side.add(new JLabel("Historial de jugadas:"), BorderLayout.NORTH);
        side.add(new JScrollPane(moveList), BorderLayout.CENTER);
        side.add(buttons, BorderLayout.SOUTH);
        return side;
    }

    private void attemptMove(String from, String to) {
        String promotion = null;
        if (game.requiresPromotion(from, to)) {
            promotion = askPromotion();
            if (promotion == null) {
                return;
            }
        }
        String chosenPromotion = promotion;
        update(() -> game.move(from, to, chosenPromotion), "Movimiento no válido");
    }

    private String askPromotion() {
        int choice = JOptionPane.showOptionDialog(this, "¿En qué pieza se convierte el peón?", "Promoción",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, PROMOTION_NAMES, PROMOTION_NAMES[0]);
        return choice < 0 ? null : PROMOTION_SYMBOLS[choice];
    }

    private void confirmResignation() {
        int choice = JOptionPane.showConfirmDialog(this, "¿Seguro que quieres abandonar la partida?",
                "Abandonar", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            update(game::resign, "No se pudo abandonar");
        }
    }

    private void leave() {
        pollingTimer.stop();
        game.leave();
        onLeave.run();
    }

    private void refresh() {
        AsyncTask.run(game::refresh, session -> session.ifPresent(this::show), error -> {
            statusLabel.setText("Sin conexión: reintentando...");
            statusLabel.setForeground(ERROR_COLOR);
        });
    }

    private void update(Callable<Optional<ClientPlayerSession>> action, String errorTitle) {
        AsyncTask.run(action, session -> session.ifPresent(this::show), error ->
                JOptionPane.showMessageDialog(this, error, errorTitle, JOptionPane.WARNING_MESSAGE));
    }

    private void show(ClientPlayerSession session) {
        ClientRoomState room = session.room();
        boolean inProgress = !room.isWaiting() && !room.isFinished();
        showHeader(session);
        showMoves(room.moves());
        boardPanel.updateBoard(room.board(), session.playsBlack());
        boardPanel.setPlayableColor(!inProgress ? null : session.playsBlack() ? "b" : "w");
        resignButton.setEnabled(inProgress);
        if (room.isFinished()) {
            pollingTimer.stop();
        }
    }

    private void showHeader(ClientPlayerSession session) {
        ClientRoomState room = session.room();
        String rival = session.playsBlack() ? room.whitePlayer() : room.blackPlayer();
        roomInfoLabel.setText(String.format("Sala %s  |  %s (%s) vs %s", room.inviteCode(), session.username(),
                GameTexts.color(session.assignedColor()), rival != null ? rival : "..."));

        if (room.isWaiting()) {
            showStatus("Comparte el código " + room.inviteCode() + " para empezar", WAITING_COLOR);
        } else if (room.isFinished()) {
            showStatus(GameTexts.result(room), ACTIVE_COLOR);
        } else {
            String check = room.check() ? "¡JAQUE! " : "";
            showStatus(check + (session.isMyTurn() ? "Tu turno" : "Turno del rival"),
                    session.isMyTurn() ? ACTIVE_COLOR : Color.DARK_GRAY);
        }
    }

    private void showStatus(String text, Color color) {
        statusLabel.setText(text);
        statusLabel.setForeground(color);
    }

    private void showMoves(List<ClientMove> moves) {
        boardPanel.highlightLastMove(moves.isEmpty()
                ? Set.of()
                : Set.of(moves.getLast().from(), moves.getLast().to()));
        if (moves.size() == movesModel.size()) {
            return;
        }
        movesModel.clear();
        for (int i = 0; i < moves.size(); i++) {
            movesModel.addElement(GameTexts.move(i + 1, moves.get(i)));
        }
        moveList.ensureIndexIsVisible(moves.size() - 1);
    }
}
