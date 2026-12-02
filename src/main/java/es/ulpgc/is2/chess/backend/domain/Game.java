package es.ulpgc.is2.chess.backend.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class Game {
    private final String id;
    private final Board board;
    private final MoveValidator validator;
    private final List<Move> moves;
    private final Instant createdAt;
    private PieceColor currentTurn;
    private GameStatus status;
    private String winner;

    public Game() {
        this(UUID.randomUUID().toString(), Board.createInitialBoard(), new ArrayList<>(),
                Instant.now(), PieceColor.WHITE, GameStatus.WAITING_FOR_PLAYER, null);
    }

    public Game(String id, Board board, List<Move> moves, Instant createdAt,
                PieceColor currentTurn, GameStatus status, String winner) {
        this.id = id;
        this.board = board;
        this.validator = new MoveValidator();
        this.moves = new ArrayList<>(moves);
        this.createdAt = createdAt;
        this.currentTurn = currentTurn;
        this.status = status;
        this.winner = winner;
    }

    public void start() {
        if (status != GameStatus.WAITING_FOR_PLAYER) {
            throw new DomainException("Game cannot be started from status: " + status);
        }
        this.status = GameStatus.IN_PROGRESS;
    }

    public Move applyMove(Position from, Position to, PieceColor playerColor, String playerName) {
        if (status != GameStatus.IN_PROGRESS) {
            throw new DomainException("Game is not in progress (current status: " + status + ")");
        }
        if (playerColor != currentTurn) {
            throw new DomainException("It is not " + playerColor + "'s turn");
        }
        if (!validator.isValidMove(board, from, to, currentTurn)) {
            throw new DomainException("Invalid move from " + from.toAlgebraic() + " to " + to.toAlgebraic());
        }

        Piece movingPiece = board.pieceAt(from).orElseThrow();
        Piece capturedPiece = board.pieceAt(to).orElse(null);

        board.removePiece(from);
        board.setPiece(to, movingPiece);

        Move move = Move.of(from, to, movingPiece, capturedPiece);
        moves.add(move);

        if (capturedPiece != null && capturedPiece.type() == PieceType.KING) {
            this.status = GameStatus.FINISHED;
            this.winner = playerName + " (" + playerColor + ")";
        } else {
            this.currentTurn = currentTurn.opposite();
        }
        return move;
    }

    public String id() { return id; }
    public Board board() { return board; }
    public List<Move> moves() { return Collections.unmodifiableList(moves); }
    public Instant createdAt() { return createdAt; }
    public PieceColor currentTurn() { return currentTurn; }
    public GameStatus status() { return status; }
    public String winner() { return winner; }
}