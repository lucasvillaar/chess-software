package es.ulpgc.is2.chess.frontend.infrastructure.ui;

import es.ulpgc.is2.chess.frontend.application.model.ClientRoomState;
import es.ulpgc.is2.chess.frontend.application.port.in.BrowseGamesUseCase;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

class RoomListPanel extends JPanel {
    private static final int REFRESH_MILLIS = 3000;

    private final BrowseGamesUseCase games;
    private final DefaultListModel<ClientRoomState> roomsModel = new DefaultListModel<>();
    private final JList<ClientRoomState> roomList = new JList<>(roomsModel);
    private final JLabel statusLabel = new JLabel(" ");
    private final JButton joinButton = new JButton("Unirse a la sala");
    private final JButton replayButton = new JButton("Ver partida");
    private final Timer refreshTimer = new Timer(REFRESH_MILLIS, e -> refresh());

    RoomListPanel(BrowseGamesUseCase games, Consumer<String> onJoinCode) {
        super(new BorderLayout(6, 6));
        this.games = games;
        setBorder(BorderFactory.createTitledBorder("Salas y partidas registradas"));

        roomList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        roomList.setCellRenderer(new RoomRenderer());
        roomList.addListSelectionListener(e -> updateButtons());
        joinButton.addActionListener(e -> onJoinCode.accept(roomList.getSelectedValue().inviteCode()));

        replayButton.addActionListener(e -> openReplay(roomList.getSelectedValue().roomId()));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(statusLabel);
        buttons.add(replayButton);
        buttons.add(joinButton);

        add(new JScrollPane(roomList), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        updateButtons();
    }

    void startRefreshing() {
        refresh();
        refreshTimer.start();
    }

    void stopRefreshing() {
        refreshTimer.stop();
    }

    private void refresh() {
        AsyncTask.run(games::listRooms, this::show, statusLabel::setText);
    }

    private void openReplay(String roomId) {
        AsyncTask.run(() -> games.openReplay(roomId),
                replay -> new ReplayDialog(SwingUtilities.getWindowAncestor(this), replay).setVisible(true),
                statusLabel::setText);
    }

    private void show(List<ClientRoomState> rooms) {
        ClientRoomState selected = roomList.getSelectedValue();
        statusLabel.setText(rooms.isEmpty() ? "Todavía no hay salas" : " ");
        roomsModel.clear();
        rooms.reversed().forEach(roomsModel::addElement);
        for (int i = 0; selected != null && i < roomsModel.size(); i++) {
            if (roomsModel.get(i).roomId().equals(selected.roomId())) {
                roomList.setSelectedIndex(i);
            }
        }
        updateButtons();
    }

    private void updateButtons() {
        ClientRoomState selected = roomList.getSelectedValue();
        joinButton.setEnabled(selected != null && selected.isWaiting());
        replayButton.setEnabled(selected != null && !selected.moves().isEmpty());
    }

    private static class RoomRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            ClientRoomState room = (ClientRoomState) value;
            String rival = room.blackPlayer() != null ? room.blackPlayer() : "?";
            String text = String.format("[%s]  %s vs %s  ·  %d jugadas  ·  %s", room.inviteCode(),
                    room.whitePlayer(), rival, room.moves().size(), GameTexts.status(room));
            return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
        }
    }
}
