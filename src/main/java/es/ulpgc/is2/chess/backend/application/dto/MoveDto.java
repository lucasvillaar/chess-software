package es.ulpgc.is2.chess.backend.application.dto;

import es.ulpgc.is2.chess.backend.domain.Move;

public record MoveDto(
        String from,
        String to,
        String piece,
        String capturedPiece,
        String promotion,
        String timestamp
) {
    public static MoveDto fromDomain(Move move) {
        return new MoveDto(
                move.from().toAlgebraic(),
                move.to().toAlgebraic(),
                move.movedPiece().code(),
                move.capturedPiece() != null ? move.capturedPiece().code() : null,
                move.promotion() != null ? move.promotion().symbol() : null,
                move.timestamp().toString()
        );
    }
}