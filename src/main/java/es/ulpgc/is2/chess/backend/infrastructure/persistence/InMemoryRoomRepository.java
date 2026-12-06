package es.ulpgc.is2.chess.backend.infrastructure.persistence;

import es.ulpgc.is2.chess.backend.application.port.out.RoomRepository;
import es.ulpgc.is2.chess.backend.domain.Room;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryRoomRepository implements RoomRepository {
    private final Map<String, Room> storage = new ConcurrentHashMap<>();

    @Override
    public void save(Room room) {
        storage.put(room.id(), room);
    }

    @Override
    public Optional<Room> findById(String roomId) {
        return Optional.ofNullable(storage.get(roomId));
    }

    @Override
    public Optional<Room> findByInviteCode(String inviteCode) {
        return storage.values().stream()
                .filter(room -> room.inviteCode().equalsIgnoreCase(inviteCode))
                .findFirst();
    }

    @Override
    public List<Room> findAll() {
        return new ArrayList<>(storage.values());
    }
}