package es.ulpgc.is2.chess.frontend.infrastructure.ui;

import es.ulpgc.is2.chess.frontend.application.model.ClientRoomState;
import es.ulpgc.is2.chess.frontend.application.model.GameReplay;

import javax.swing.*;
import java.awt.*;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Set;

class ReplayDialog extends JDialog {
    private static final int AUTOPLAY_MILLIS = 1000;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.systemDefault());

    private final GameReplay replay;
    private final ChessBoardPanel boardPanel = new ChessBoardPanel((from, to) -> { });
    private final DefaultListModel<String> movesModel = new DefaultListModel<>();
    private final JList<String> moveList = new JList<>(movesModel);
    private final JLabel positionLabel = new JLabel("", SwingConstants.CENTER);
    private final JButton firstButton = button("|<", () -> replay().first());
    private final JButton previousButton = button("<", () -> replay().previous());
    private final JButton playButton = new JButton("Reproducir");
    private final JButton nextButton = button(">", () -> replay().next());
    private final JButton lastButton = button(">|", () -> replay().last());
    private final Timer autoplay = new Timer(AUTOPLAY_MILLIS, e -> advance());

    ReplayDialog(Window owner, GameReplay replay) {
        super(owner, "Reproductor de partidas", ModalityType.MODELESS);
        this.replay = replay;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel content = new JPanel(new BorderLayout(12, 12));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        content.add(buildHeader(), BorderLayout.NORTH);
        content.add(boardPanel, BorderLayout.CENTER);
        content.add(buildMoveList(), BorderLayout.EAST);
        content.add(buildControls(), BorderLayout.SOUTH);
        add(content);
        pack();
        setLocationRelativeTo(owner);
        refresh();
    }

    @Override
    public void dispose() {
        autoplay.stop();
        super.dispose();
    }

    private GameReplay replay() {
        return replay;
    }

    private JLabel buildHeader() {
        ClientRoomState room = replay.room();
        String rival = room.blackPlayer() != null ? room.blackPlayer() : "?";
        JLabel header = new JLabel(String.format("%s vs %s  ·  %s  ·  %s", room.whitePlayer(), rival,
                DATE.format(Instant.parse(replay.createdAt())), GameTexts.status(room)));
        header.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        return header;
    }

    private JScrollPane buildMoveList() {
        movesModel.addElement("Posición inicial");
        for (int i = 0; i < replay.lastIndex(); i++) {
            movesModel.addElement(GameTexts.move(i + 1, replay.room().moves().get(i)));
        }
        moveList.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        moveList.addListSelectionListener(e -> {
            int selected = moveList.getSelectedIndex();
            if (selected >= 0 && selected != replay.index()) {
                replay.goTo(selected);
                refresh();
            }
        });
        JScrollPane scroll = new JScrollPane(moveList);
        scroll.setPreferredSize(new Dimension(230, 0));
        return scroll;
    }

    private JPanel buildControls() {
        playButton.addActionListener(e -> toggleAutoplay());
        JPanel controls = new JPanel(new FlowLayout());
        for (JButton button : new JButton[]{firstButton, previousButton, playButton, nextButton, lastButton}) {
            controls.add(button);
        }
        controls.add(positionLabel);
        return controls;
    }

    private JButton button(String text, Runnable navigation) {
        JButton button = new JButton(text);
        button.addActionListener(e -> {
            navigation.run();
            refresh();
        });
        return button;
    }

    private void toggleAutoplay() {
        if (autoplay.isRunning()) {
            autoplay.stop();
        } else {
            autoplay.start();
        }
        refresh();
    }

    private void advance() {
        replay.next();
        refresh();
    }

    private void refresh() {
        if (replay.isAtEnd()) {
            autoplay.stop();
        }
        boardPanel.updateBoard(replay.board(), false);
        boardPanel.highlightLastMove(replay.lastMove().map(m -> Set.of(m.from(), m.to())).orElse(Set.of()));
        moveList.setSelectedIndex(replay.index());
        moveList.ensureIndexIsVisible(replay.index());
        positionLabel.setText("Jugada " + replay.index() + " de " + replay.lastIndex());
        firstButton.setEnabled(!replay.isAtStart());
        previousButton.setEnabled(!replay.isAtStart());
        nextButton.setEnabled(!replay.isAtEnd());
        lastButton.setEnabled(!replay.isAtEnd());
        playButton.setEnabled(!replay.isAtEnd());
        playButton.setText(autoplay.isRunning() ? "Pausar" : "Reproducir");
    }
}
