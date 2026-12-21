package es.ulpgc.is2.chess.backend.application.port.in;

import es.ulpgc.is2.chess.backend.application.dto.GameHistoryDto;

public interface GameHistoryUseCase {
    GameHistoryDto getHistory(String roomId);
}
