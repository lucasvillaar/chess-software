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
        return playMove(playerId, from, to, null);
    }

    public Move playMove(String playerId, Position from, Position to, PieceType promotion) {
        PieceColor color = colorOf(playerId);
        return game.applyMove(from, to, promotion, color, playerOf(color).username());
    }

    public void resign(String playerId) {
        PieceColor opponent = colorOf(playerId).opposite();
        if (blackPlayer == null) {
            throw new DomainException("Cannot resign before an opponent joins");
        }
        game.resign(opponent, playerOf(opponent).username());
    }

    private User playerOf(PieceColor color) {
        return color == PieceColor.WHITE ? whitePlayer : blackPlayer;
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
