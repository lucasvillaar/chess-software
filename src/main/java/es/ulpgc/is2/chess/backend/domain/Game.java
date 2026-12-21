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
    private GameResult result;
    private String winner;

    public Game() {
        this(UUID.randomUUID().toString(), Board.createInitialBoard(), new ArrayList<>(),
                Instant.now(), PieceColor.WHITE, GameStatus.WAITING_FOR_PLAYER, null, null);
    }

    public Game(String id, Board board, List<Move> moves, Instant createdAt,
                PieceColor currentTurn, GameStatus status, GameResult result, String winner) {
        this.id = id;
        this.board = board;
        this.validator = new MoveValidator();
        this.moves = new ArrayList<>(moves);
        this.createdAt = createdAt;
        this.currentTurn = currentTurn;
        this.status = status;
        this.result = result;
        this.winner = winner;
    }

    public void start() {
        if (status != GameStatus.WAITING_FOR_PLAYER) {
            throw new DomainException("Game cannot be started from status: " + status);
        }
        this.status = GameStatus.IN_PROGRESS;
    }

    public Move applyMove(Position from, Position to, PieceType promotion,
                          PieceColor playerColor, String playerName) {
        requireInProgress();
        if (playerColor != currentTurn) {
            throw new DomainException("It is not " + playerColor + "'s turn");
        }
        if (!validator.isValidMove(board, moves, from, to, currentTurn)) {
            throw new DomainException("Invalid move from " + from.toAlgebraic() + " to " + to.toAlgebraic());
        }

        Piece movingPiece = board.pieceAt(from).orElseThrow();
        Piece capturedPiece = board.pieceAt(to).orElse(null);

        Move move = Move.of(from, to, movingPiece, capturedPiece, promotionFor(movingPiece, to, promotion));
        board.apply(move);
        moves.add(move);

        currentTurn = currentTurn.opposite();
        finishIfNoLegalMoves(describe(playerName, playerColor));
        return move;
    }

    public void resign(PieceColor opponentColor, String opponentName) {
        requireInProgress();
        finish(GameResult.RESIGNATION, describe(opponentName, opponentColor));
    }

    private void requireInProgress() {
        if (status != GameStatus.IN_PROGRESS) {
            throw new DomainException("Game is not in progress (current status: " + status + ")");
        }
    }

    private static String describe(String playerName, PieceColor color) {
        return playerName + " (" + color + ")";
    }

    private PieceType promotionFor(Piece piece, Position to, PieceType requested) {
        boolean reachesLastRow = to.row() == piece.color().opposite().homeRow();
        if (piece.type() != PieceType.PAWN || !reachesLastRow) {
            return null;
        }
        if (requested == null) {
            return PieceType.QUEEN;
        }
        if (!requested.isPromotable()) {
            throw new DomainException("A pawn cannot be promoted to " + requested);
        }
        return requested;
    }

    private void finishIfNoLegalMoves(String lastPlayer) {
        if (validator.hasLegalMoves(board, moves, currentTurn)) {
            return;
        }
        if (isCheck()) {
            finish(GameResult.CHECKMATE, lastPlayer);
        } else {
            finish(GameResult.STALEMATE, null);
        }
    }

    private void finish(GameResult result, String winner) {
        this.status = GameStatus.FINISHED;
        this.result = result;
        this.winner = winner;
    }

    public List<Board> replay() {
        List<Board> positions = new ArrayList<>();
        Board current = Board.createInitialBoard();
        positions.add(current);
        for (Move move : moves) {
            current = current.copy();
            current.apply(move);
            positions.add(current);
        }
        return positions;
    }

    public boolean isCheck() {
        return validator.isInCheck(board, currentTurn);
    }

    public String id() { return id; }
    public Board board() { return board; }
    public List<Move> moves() { return Collections.unmodifiableList(moves); }
    public Instant createdAt() { return createdAt; }
    public PieceColor currentTurn() { return currentTurn; }
    public GameStatus status() { return status; }
    public GameResult result() { return result; }
    public String winner() { return winner; }
}