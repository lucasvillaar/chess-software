package es.ulpgc.is2.chess.frontend.application.model;

public record ClientMove(
        String from,
        String to,
        String piece,
        String capturedPiece,
        String promotion
) {}
