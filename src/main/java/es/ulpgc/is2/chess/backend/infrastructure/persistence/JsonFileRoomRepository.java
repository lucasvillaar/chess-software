package es.ulpgc.is2.chess.backend.infrastructure.persistence;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import es.ulpgc.is2.chess.backend.application.port.out.RoomRepository;
import es.ulpgc.is2.chess.backend.domain.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class JsonFileRoomRepository implements RoomRepository {
    private final Path filePath;
    private final ObjectMapper objectMapper;
    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    private final Map<String, Room> cache = new LinkedHashMap<>();

    public JsonFileRoomRepository(Path filePath) {
        this.filePath = Objects.requireNonNull(filePath, "File path cannot be null");
        this.objectMapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        loadFromDisk();
    }

    @Override
    public void save(Room room) {
        lock.writeLock().lock();
        try {
            cache.put(room.id(), room);
            flushToDisk();
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public Optional<Room> findById(String roomId) {
        lock.readLock().lock();
        try {
            return Optional.ofNullable(cache.get(roomId));
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public Optional<Room> findByInviteCode(String inviteCode) {
        lock.readLock().lock();
        try {
            return cache.values().stream()
                    .filter(room -> room.inviteCode().equalsIgnoreCase(inviteCode))
                    .findFirst();
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public List<Room> findAll() {
        lock.readLock().lock();
        try {
            return new ArrayList<>(cache.values());
        } finally {
            lock.readLock().unlock();
        }
    }

    private void loadFromDisk() {
        lock.writeLock().lock();
        try {
            if (!Files.exists(filePath)) {
                return;
            }
            byte[] bytes = Files.readAllBytes(filePath);
            if (bytes.length == 0) {
                return;
            }
            List<StoredRoom> storedRooms = objectMapper.readValue(bytes, new TypeReference<>() {});
            cache.clear();
            for (StoredRoom stored : storedRooms) {
                Room restored = toDomain(stored);
                cache.put(restored.id(), restored);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load rooms from JSON file: " + filePath, e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void flushToDisk() {
        try {
            if (filePath.getParent() != null) {
                Files.createDirectories(filePath.getParent());
            }
            List<StoredRoom> snapshot = cache.values().stream()
                    .map(this::toStored)
                    .toList();

            Path tempFile = filePath.resolveSibling(filePath.getFileName() + ".tmp");
            objectMapper.writeValue(tempFile.toFile(), snapshot);
            Files.move(tempFile, filePath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to persist rooms to JSON file: " + filePath, e);
        }
    }

    private StoredRoom toStored(Room room) {
        Game game = room.game();
        List<StoredMove> moves = game.moves().stream()
                .map(m -> new StoredMove(
                        m.from().toAlgebraic(),
                        m.to().toAlgebraic(),
                        m.movedPiece().type().name(),
                        m.movedPiece().color().name(),
                        m.capturedPiece() != null ? m.capturedPiece().type().name() : null,
                        m.capturedPiece() != null ? m.capturedPiece().color().name() : null,
                        m.timestamp().toString()
                ))
                .toList();

        return new StoredRoom(
                room.id(),
                room.inviteCode(),
                new StoredUser(room.whitePlayer().id(), room.whitePlayer().username()),
                room.blackPlayer().map(u -> new StoredUser(u.id(), u.username())).orElse(null),
                new StoredGame(
                        game.id(),
                        game.board().toCodeMatrix(),
                        moves,
                        game.createdAt().toString(),
                        game.currentTurn().name(),
                        game.status().name(),
                        game.result() != null ? game.result().name() : null,
                        game.winner()
                )
        );
    }

    private Room toDomain(StoredRoom stored) {
        User white = new User(stored.whitePlayer().id(), stored.whitePlayer().username());
        User black = stored.blackPlayer() != null
                ? new User(stored.blackPlayer().id(), stored.blackPlayer().username())
                : null;

        StoredGame sg = stored.game();
        Board board = Board.createEmptyBoard();
        String[][] matrix = sg.board();
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                String code = matrix[row][col];
                if (code != null && !code.isBlank()) {
                    board.setPiece(new Position(row, col), parsePieceCode(code));
                }
            }
        }

        List<Move> moves = sg.moves().stream()
                .map(sm -> new Move(
                        Position.fromAlgebraic(sm.from()),
                        Position.fromAlgebraic(sm.to()),
                        new Piece(PieceType.valueOf(sm.movedType()), PieceColor.valueOf(sm.movedColor())),
                        sm.capturedType() != null
                                ? new Piece(PieceType.valueOf(sm.capturedType()), PieceColor.valueOf(sm.capturedColor()))
                                : null,
                        Instant.parse(sm.timestamp())
                ))
                .toList();

        Game game = new Game(
                sg.id(),
                board,
                moves,
                Instant.parse(sg.createdAt()),
                PieceColor.valueOf(sg.currentTurn()),
                GameStatus.valueOf(sg.status()),
                sg.result() != null ? GameResult.valueOf(sg.result()) : null,
                sg.winner()
        );

        return Room.restore(stored.id(), stored.inviteCode(), white, black, game);
    }

    private Piece parsePieceCode(String code) {
        PieceColor color = (code.charAt(0) == 'w') ? PieceColor.WHITE : PieceColor.BLACK;
        PieceType type = switch (code.substring(1)) {
            case "K" -> PieceType.KING;
            case "Q" -> PieceType.QUEEN;
            case "R" -> PieceType.ROOK;
            case "B" -> PieceType.BISHOP;
            case "N" -> PieceType.KNIGHT;
            case "P" -> PieceType.PAWN;
            default -> throw new IllegalArgumentException("Unknown piece code: " + code);
        };
        return new Piece(type, color);
    }

    private record StoredRoom(String id, String inviteCode, StoredUser whitePlayer, StoredUser blackPlayer, StoredGame game) {}
    private record StoredUser(String id, String username) {}
    private record StoredGame(String id, String[][] board, List<StoredMove> moves, String createdAt, String currentTurn, String status, String result, String winner) {}
    private record StoredMove(String from, String to, String movedType, String movedColor, String capturedType, String capturedColor, String timestamp) {}
}