package es.ulpgc.is2.chess.backend.application.port.out;

import es.ulpgc.is2.chess.backend.domain.Room;
import java.util.List;
import java.util.Optional;

public interface RoomRepository {
    void save(Room room);
    Optional<Room> findById(String roomId);
    Optional<Room> findByInviteCode(String inviteCode);
    List<Room> findAll();
}