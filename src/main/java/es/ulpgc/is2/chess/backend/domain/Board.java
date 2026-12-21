package es.ulpgc.is2.chess.backend.domain;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Optional;

public class Board implements Iterable<Position> {
    private final Piece[][] squares;

    private Board() {
        this.squares = new Piece[8][8];
    }

    public static Board createEmptyBoard() {
        return new Board();
    }

    public static Board createInitialBoard() {
        Board board = new Board();
        board.setupBackRank(0, PieceColor.BLACK);
        board.setupPawnRank(1, PieceColor.BLACK);
        board.setupPawnRank(6, PieceColor.WHITE);
        board.setupBackRank(7, PieceColor.WHITE);
        return board;
    }

    private void setupBackRank(int row, PieceColor color) {
        PieceType[] order = {
                PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
                PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK
        };
        for (int col = 0; col < 8; col++) {
            squares[row][col] = new Piece(order[col], color);
        }
    }

    private void setupPawnRank(int row, PieceColor color) {
        for (int col = 0; col < 8; col++) {
            squares[row][col] = new Piece(PieceType.PAWN, color);
        }
    }

    public Optional<Piece> pieceAt(Position position) {
        return Optional.ofNullable(squares[position.row()][position.col()]);
    }

    public void setPiece(Position position, Piece piece) {
        squares[position.row()][position.col()] = piece;
    }

    public void removePiece(Position position) {
        squares[position.row()][position.col()] = null;
    }

    public boolean isEmpty(Position position) {
        return pieceAt(position).isEmpty();
    }

    public boolean hasPieceOf(Position position, PieceColor color) {
        return pieceAt(position).filter(piece -> piece.color() == color).isPresent();
    }

    public Optional<Position> findKing(PieceColor color) {
        Piece king = new Piece(PieceType.KING, color);
        for (Position position : this) {
            if (pieceAt(position).filter(king::equals).isPresent()) {
                return Optional.of(position);
            }
        }
        return Optional.empty();
    }

    public Board copy() {
        Board copy = new Board();
        for (Position position : this) {
            copy.setPiece(position, squares[position.row()][position.col()]);
        }
        return copy;
    }

    public void movePiece(Position from, Position to) {
        Piece piece = pieceAt(from)
                .orElseThrow(() -> new IllegalArgumentException("No piece at " + from.toAlgebraic()));
        removePiece(from);
        setPiece(to, piece);
        if (piece.type() == PieceType.KING && Math.abs(to.col() - from.col()) == 2) {
            moveCastlingRook(from, to);
        }
    }

    public void apply(Move move) {
        movePiece(move.from(), move.to());
        if (move.promotion() != null) {
            setPiece(move.to(), new Piece(move.promotion(), move.movedPiece().color()));
        }
    }

    private void moveCastlingRook(Position kingFrom, Position kingTo) {
        boolean kingside = kingTo.col() > kingFrom.col();
        Position rookFrom = new Position(kingFrom.row(), kingside ? 7 : 0);
        Position rookTo = new Position(kingFrom.row(), kingside ? kingTo.col() - 1 : kingTo.col() + 1);
        setPiece(rookTo, squares[rookFrom.row()][rookFrom.col()]);
        removePiece(rookFrom);
    }

    public boolean isPathClear(Position from, Position to) {
        int dRow = Integer.compare(to.row(), from.row());
        int dCol = Integer.compare(to.col(), from.col());
        int currRow = from.row() + dRow;
        int currCol = from.col() + dCol;

        while (currRow != to.row() || currCol != to.col()) {
            if (squares[currRow][currCol] != null) {
                return false;
            }
            currRow += dRow;
            currCol += dCol;
        }
        return true;
    }

    public String[][] toCodeMatrix() {
        String[][] matrix = new String[8][8];
        for (Position pos : this) {
            Piece p = squares[pos.row()][pos.col()];
            matrix[pos.row()][pos.col()] = (p != null) ? p.code() : "";
        }
        return matrix;
    }

    @Override
    public Iterator<Position> iterator() {
        return new Iterator<>() {
            private int index = 0;

            @Override
            public boolean hasNext() {
                return index < 64;
            }

            @Override
            public Position next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                Position pos = new Position(index / 8, index % 8);
                index++;
                return pos;
            }
        };
    }
}