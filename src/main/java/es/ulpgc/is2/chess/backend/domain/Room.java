package es.ulpgc.is2.chess.backend.domain;

import java.security.SecureRandom;
import java.util.Optional;
import java.util.UUID;

public class Room {
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final String id;
    private final String inviteCode;
    private final User whitePlayer;
    private User blackPlayer;
    private final Game game;

    private Room(String id, String inviteCode, User whitePlayer, User blackPlayer, Game game) {
        this.id = id;
        this.inviteCode = inviteCode;
        this.whitePlayer = whitePlayer;
        this.blackPlayer = blackPlayer;
        this.game = game;
    }

    public static Room createWithHost(User host) {
        return new Room(UUID.randomUUID().toString(), generateInviteCode(), host, null, new Game());
    }

    public static Room restore(String id, String inviteCode, User whitePlayer, User blackPlayer, Game game) {
        return new Room(id, inviteCode, whitePlayer, blackPlayer, game);
    }

    private static String generateInviteCode() {
        StringBuilder sb = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
        }
        return sb.toString();
    }

    public void join(User guest) {
        if (blackPlayer != null) {
            throw new DomainException("Room is already full");
        }
        if (whitePlayer.id().equals(guest.id())) {
            throw new DomainException("Host cannot join their own room as guest");
        }
        this.blackPlayer = guest;
        this.game.start();
    }

    public Move playMove(String playerId, Position from, Position to) {
        if (whitePlayer.id().equals(playerId)) {
            return game.applyMove(from, to, PieceColor.WHITE, whitePlayer.username());
        }
        if (blackPlayer != null && blackPlayer.id().equals(playerId)) {
            return game.applyMove(from, to, PieceColor.BLACK, blackPlayer.username());
        }
        throw new DomainException("User does not belong to this room");
    }

    public PieceColor colorOf(String playerId) {
        if (whitePlayer.id().equals(playerId)) return PieceColor.WHITE;
        if (blackPlayer != null && blackPlayer.id().equals(playerId)) return PieceColor.BLACK;
        throw new DomainException("User does not belong to this room");
    }

    public String id() { return id; }
    public String inviteCode() { return inviteCode; }
    public User whitePlayer() { return whitePlayer; }
    public Optional<User> blackPlayer() { return Optional.ofNullable(blackPlayer); }
    public Game game() { return game; }
    public boolean isAvailable() { return blackPlayer == null && game.status() == GameStatus.WAITING_FOR_PLAYER; }
}
