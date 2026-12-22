package es.ulpgc.is2.chess.frontend.infrastructure.ui;

import javax.swing.*;
import java.awt.*;
import java.util.Set;
import java.util.function.BiConsumer;

public class ChessBoardPanel extends JPanel {
    private static final Color LIGHT_SQUARE = new Color(240, 217, 181);
    private static final Color DARK_SQUARE = new Color(181, 136, 99);
    private static final Color SELECTED_SQUARE = new Color(246, 246, 105);
    private static final Color LAST_MOVE_SQUARE = new Color(205, 210, 106);

    private final JButton[][] squareButtons = new JButton[8][8];
    private final BiConsumer<String, String> onMoveAttempt;

    private String[][] currentBoard = new String[8][8];
    private boolean flippedForBlack = false;
    private String selectedSquare = null;
    private String playableColor = null;
    private Set<String> lastMoveSquares = Set.of();

    public ChessBoardPanel(BiConsumer<String, String> onMoveAttempt) {
        this.onMoveAttempt = onMoveAttempt;
        setLayout(new GridLayout(8, 8));
        setBorder(BorderFactory.createLineBorder(new Color(60, 40, 25), 3));
        setPreferredSize(new Dimension(520, 520));
        initializeSquares();
    }

    private void initializeSquares() {
        Font pieceFont = new Font("Segoe UI Symbol", Font.PLAIN, 36);
        for (int visualRow = 0; visualRow < 8; visualRow++) {
            for (int visualCol = 0; visualCol < 8; visualCol++) {
                final int r = visualRow;
                final int c = visualCol;
                JButton btn = new JButton();
                btn.setFont(pieceFont);
                btn.setMargin(new Insets(0, 0, 0, 0));
                btn.setFocusPainted(false);
                btn.setBorderPainted(false);
                btn.setContentAreaFilled(false);
                btn.setOpaque(true);
                btn.addActionListener(e -> handleSquareClick(r, c));
                squareButtons[visualRow][visualCol] = btn;
                add(btn);
            }
        }
    }

    public void updateBoard(String[][] boardMatrix, boolean playAsBlack) {
        this.flippedForBlack = playAsBlack;
        if (boardMatrix != null) {
            this.currentBoard = boardMatrix;
        }
        refreshView();
    }

    /** Only pieces of this color ("w" or "b") can be selected; null makes the board read-only. */
    public void setPlayableColor(String color) {
        this.playableColor = color;
        if (color == null) {
            this.selectedSquare = null;
        }
        refreshView();
    }

    public void highlightLastMove(Set<String> squares) {
        this.lastMoveSquares = squares;
        refreshView();
    }

    private void handleSquareClick(int visualRow, int visualCol) {
        int boardRow = flippedForBlack ? 7 - visualRow : visualRow;
        int boardCol = flippedForBlack ? 7 - visualCol : visualCol;
        String clickedAlgebraic = toAlgebraic(boardRow, boardCol);

        if (isPlayable(currentBoard[boardRow][boardCol])) {
            selectedSquare = clickedAlgebraic.equals(selectedSquare) ? null : clickedAlgebraic;
            refreshView();
            return;
        }
        if (selectedSquare == null) {
            return;
        }

        String from = selectedSquare;
        selectedSquare = null;
        refreshView();
        onMoveAttempt.accept(from, clickedAlgebraic);
    }

    private boolean isPlayable(String pieceCode) {
        return playableColor != null && pieceCode != null && pieceCode.startsWith(playableColor);
    }

    private void refreshView() {
        for (int visualRow = 0; visualRow < 8; visualRow++) {
            for (int visualCol = 0; visualCol < 8; visualCol++) {
                int boardRow = flippedForBlack ? 7 - visualRow : visualRow;
                int boardCol = flippedForBlack ? 7 - visualCol : visualCol;
                String algebraic = toAlgebraic(boardRow, boardCol);

                JButton btn = squareButtons[visualRow][visualCol];
                boolean isLight = (boardRow + boardCol) % 2 == 0;
                if (algebraic.equals(selectedSquare)) {
                    btn.setBackground(SELECTED_SQUARE);
                } else if (lastMoveSquares.contains(algebraic)) {
                    btn.setBackground(LAST_MOVE_SQUARE);
                } else {
                    btn.setBackground(isLight ? LIGHT_SQUARE : DARK_SQUARE);
                }

                String code = currentBoard[boardRow][boardCol];
                btn.setText(toUnicodeSymbol(code));
                btn.setToolTipText(algebraic);
            }
        }
        revalidate();
        repaint();
    }

    private String toAlgebraic(int boardRow, int boardCol) {
        char file = (char) ('a' + boardCol);
        int rank = 8 - boardRow;
        return "" + file + rank;
    }

    private String toUnicodeSymbol(String code) {
        if (code == null || code.isBlank()) {
            return "";
        }
        return switch (code) {
            case "wK" -> "♔";
            case "wQ" -> "♕";
            case "wR" -> "♖";
            case "wB" -> "♗";
            case "wN" -> "♘";
            case "wP" -> "♙";
            case "bK" -> "♚";
            case "bQ" -> "♛";
            case "bR" -> "♜";
            case "bB" -> "♝";
            case "bN" -> "♞";
            case "bP" -> "♟";
            default -> code;
        };
    }
}