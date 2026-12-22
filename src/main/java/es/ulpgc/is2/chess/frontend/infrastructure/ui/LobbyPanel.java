package es.ulpgc.is2.chess.frontend.infrastructure.ui;

import es.ulpgc.is2.chess.frontend.application.model.ClientPlayerSession;
import es.ulpgc.is2.chess.frontend.application.port.in.BrowseGamesUseCase;
import es.ulpgc.is2.chess.frontend.application.port.in.PlayGameUseCase;

import javax.swing.*;
import java.awt.*;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

class LobbyPanel extends JPanel {
    private final PlayGameUseCase game;
    private final Consumer<ClientPlayerSession> onEnterRoom;
    private final JTextField usernameField = new JTextField("Jugador1", 15);
    private final JTextField inviteCodeField = new JTextField(10);
    private final JLabel statusLabel = new JLabel(" ", SwingConstants.CENTER);
    private final RoomListPanel roomListPanel;

    LobbyPanel(PlayGameUseCase game, BrowseGamesUseCase games, Consumer<ClientPlayerSession> onEnterRoom) {
        super(new BorderLayout(12, 12));
        this.game = game;
        this.onEnterRoom = onEnterRoom;
        this.roomListPanel = new RoomListPanel(games, this::joinRoom);
        setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        JLabel title = new JLabel("Ajedrez Multijugador por Salas", SwingConstants.CENTER);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        statusLabel.setForeground(new Color(180, 30, 30));

        JPanel center = new JPanel(new BorderLayout(12, 12));
        center.add(buildAccessForm(), BorderLayout.NORTH);
        center.add(roomListPanel, BorderLayout.CENTER);

        add(title, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
    }

    void open() {
        roomListPanel.startRefreshing();
    }

    private JPanel buildAccessForm() {
        JButton createButton = new JButton("Crear nueva sala (Blancas)");
        createButton.addActionListener(e -> createRoom());
        JButton joinButton = new JButton("Unirse con código (Negras)");
        joinButton.addActionListener(e -> joinRoom(inviteCodeField.getText()));

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.add(new JLabel("Tu nombre de jugador:"));
        form.add(usernameField);
        form.add(new JLabel("Código de invitación:"));
        form.add(inviteCodeField);
        form.add(createButton);
        form.add(joinButton);

        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.add(form);
        return wrapper;
    }

    private void createRoom() {
        String username = usernameField.getText();
        enter("Creando sala...", () -> game.createRoom(username));
    }

    private void joinRoom(String inviteCode) {
        String username = usernameField.getText();
        enter("Uniéndose a la sala...", () -> game.joinRoom(inviteCode, username));
    }

    private void enter(String progress, Callable<Optional<ClientPlayerSession>> action) {
        statusLabel.setText(progress);
        AsyncTask.run(action, session -> {
            statusLabel.setText(" ");
            session.ifPresent(entered -> {
                roomListPanel.stopRefreshing();
                onEnterRoom.accept(entered);
            });
        }, statusLabel::setText);
    }
}
