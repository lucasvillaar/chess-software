package es.ulpgc.is2.chess.frontend.infrastructure.ui;

import es.ulpgc.is2.chess.frontend.application.model.ClientMove;
import es.ulpgc.is2.chess.frontend.application.model.ClientPlayerSession;
import es.ulpgc.is2.chess.frontend.application.model.ClientRoomState;
import es.ulpgc.is2.chess.frontend.application.port.out.ChessServerGateway;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Objects;

public class ChessFrame extends JFrame {
    private final ChessServerGateway gateway;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel rootContainer = new JPanel(cardLayout);

    // Componentes del Lobby
    private final JTextField usernameField = new JTextField("Jugador1", 15);
    private final JTextField inviteCodeField = new JTextField(10);
    private final JLabel lobbyStatusLabel = new JLabel(" ");

    // Componentes de Partida
    private final JLabel roomInfoLabel = new JLabel("Sala: -");
    private final JLabel turnStatusLabel = new JLabel("Esperando oponente...");
    private final DefaultListModel<String> moveHistoryModel = new DefaultListModel<>();
    private final ChessBoardPanel boardPanel;
    private final Timer pollingTimer;

    private ClientPlayerSession session;

    public ChessFrame(ChessServerGateway gateway) {
        super("Chess Software — ULPGC IS2");
        this.gateway = Objects.requireNonNull(gateway, "ChessServerGateway cannot be null");
        this.boardPanel = new ChessBoardPanel(this::handleMoveAttempt);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(820, 620));
        setLocationRelativeTo(null);

        rootContainer.add(buildLobbyPanel(), "LOBBY");
        rootContainer.add(buildGamePanel(), "GAME");
        add(rootContainer);

        this.pollingTimer = new Timer(1500, e -> refreshRoomStateAsync());
    }

    private JPanel buildLobbyPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("Ajedrez Multijugador por Salas", SwingConstants.CENTER);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        panel.add(title, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 1;
        panel.add(new JLabel("Tu nombre de jugador:"), gbc);
        gbc.gridx = 1;
        panel.add(usernameField, gbc);

        JButton createRoomBtn = new JButton("Crear Nueva Sala (Blancas)");
        createRoomBtn.addActionListener(e -> onCreateRoom());
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        panel.add(createRoomBtn, gbc);

        gbc.gridy = 3;
        panel.add(new JSeparator(), gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 4;
        panel.add(new JLabel("Código de invitación:"), gbc);
        gbc.gridx = 1;
        panel.add(inviteCodeField, gbc);

        JButton joinRoomBtn = new JButton("Unirse a Sala (Negras)");
        joinRoomBtn.addActionListener(e -> onJoinRoom());
        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        panel.add(joinRoomBtn, gbc);

        lobbyStatusLabel.setForeground(new Color(180, 30, 30));
        lobbyStatusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        gbc.gridy = 6;
        panel.add(lobbyStatusLabel, gbc);

        return panel;
    }

    private JPanel buildGamePanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Barra superior
        JPanel topBar = new JPanel(new BorderLayout());
        roomInfoLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        turnStatusLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        turnStatusLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        topBar.add(roomInfoLabel, BorderLayout.WEST);
        topBar.add(turnStatusLabel, BorderLayout.EAST);
        panel.add(topBar, BorderLayout.NORTH);

        // Centro: tablero
        JPanel boardWrapper = new JPanel(new GridBagLayout());
        boardWrapper.add(boardPanel);
        panel.add(boardWrapper, BorderLayout.CENTER);

        // Derecha: historial de movimientos
        JPanel sidePanel = new JPanel(new BorderLayout(6, 6));
        sidePanel.setPreferredSize(new Dimension(220, 0));
        sidePanel.add(new JLabel("Historial de Jugadas:"), BorderLayout.NORTH);
        JList<String> moveList = new JList<>(moveHistoryModel);
        moveList.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        sidePanel.add(new JScrollPane(moveList), BorderLayout.CENTER);
        panel.add(sidePanel, BorderLayout.EAST);

        return panel;
    }

    private void onCreateRoom() {
        String username = usernameField.getText().trim();
        if (username.isEmpty()) {
            lobbyStatusLabel.setText("Introduce un nombre de usuario.");
            return;
        }
        lobbyStatusLabel.setText("Creando sala...");
        runAsync(
                () -> gateway.createRoom(username),
                createdSession -> enterGameRoom(createdSession),
                err -> lobbyStatusLabel.setText(err)
        );
    }

    private void onJoinRoom() {
        String username = usernameField.getText().trim();
        String code = inviteCodeField.getText().trim();
        if (username.isEmpty() || code.isEmpty()) {
            lobbyStatusLabel.setText("Introduce tu nombre y el código de sala.");
            return;
        }
        lobbyStatusLabel.setText("Uniéndose a sala...");
        runAsync(
                () -> gateway.joinRoom(code, username),
                joinedSession -> enterGameRoom(joinedSession),
                err -> lobbyStatusLabel.setText(err)
        );
    }

    private void enterGameRoom(ClientPlayerSession playerSession) {
        this.session = playerSession;
        applyRoomState(playerSession.room());
        cardLayout.show(rootContainer, "GAME");
        pollingTimer.start();
    }

    private void handleMoveAttempt(String from, String to) {
        if (session == null) {
            return;
        }
        runAsync(
                () -> gateway.sendMove(session.room().roomId(), session.playerId(), from, to),
                updatedRoom -> {
                    session = new ClientPlayerSession(
                            session.playerId(),
                            session.username(),
                            session.assignedColor(),
                            updatedRoom
                    );
                    applyRoomState(updatedRoom);
                },
                err -> JOptionPane.showMessageDialog(this, err, "Movimiento no válido", JOptionPane.WARNING_MESSAGE)
        );
    }

    private void refreshRoomStateAsync() {
        if (session == null) {
            return;
        }
        runAsync(
                () -> gateway.getRoomState(session.room().roomId()),
                updatedRoom -> {
                    session = new ClientPlayerSession(
                            session.playerId(),
                            session.username(),
                            session.assignedColor(),
                            updatedRoom
                    );
                    applyRoomState(updatedRoom);
                },
                err -> turnStatusLabel.setText("Reconectando con servidor...")
        );
    }

    private void applyRoomState(ClientRoomState room) {
        boolean isBlack = "BLACK".equalsIgnoreCase(session.assignedColor());
        boardPanel.updateBoard(room.board(), isBlack);

        String opponent = isBlack
                ? room.whitePlayer()
                : (room.blackPlayer() != null ? room.blackPlayer() : "Esperando rival...");
        roomInfoLabel.setText(String.format("Código: %s  |  Tú (%s): %s  vs  %s",
                room.inviteCode(),
                isBlack ? "Negras" : "Blancas",
                session.username(),
                opponent));

        if ("WAITING_FOR_PLAYER".equals(room.status())) {
            turnStatusLabel.setText("Comparte el código " + room.inviteCode() + " para empezar");
            turnStatusLabel.setForeground(new Color(180, 110, 0));
        } else if ("FINISHED".equals(room.status())) {
            turnStatusLabel.setText("Partida terminada — Ganador: " + room.winner());
            turnStatusLabel.setForeground(new Color(0, 128, 0));
            pollingTimer.stop();
        } else {
            boolean myTurn = session.assignedColor().equalsIgnoreCase(room.currentTurn());
            turnStatusLabel.setText(myTurn ? "TU TURNO (" + room.currentTurn() + ")" : "Turno del rival (" + room.currentTurn() + ")");
            turnStatusLabel.setForeground(myTurn ? new Color(0, 120, 40) : Color.DARK_GRAY);
        }

        moveHistoryModel.clear();
        List<ClientMove> moves = room.moves();
        for (int i = 0; i < moves.size(); i++) {
            ClientMove m = moves.get(i);
            moveHistoryModel.addElement(String.format("%d. %s: %s -> %s", i + 1, m.piece(), m.from(), m.to()));
        }
    }

    private <T> void runAsync(java.util.concurrent.Callable<T> task,
                              java.util.function.Consumer<T> onSuccess,
                              java.util.function.Consumer<String> onError) {
        SwingWorker<T, Void> worker = new SwingWorker<>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    onError.accept(cause.getMessage());
                }
            }
        };
        worker.execute();
    }
}