package es.ulpgc.is2.chess.backend.domain;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChessDomainTest {

    @Test
    void shouldCreateRoomWithSixCharInviteCodeAndAllowGuestToJoin() {
        User alice = User.create("Alice");
        User bob = User.create("Bob");

        Room room = Room.createWithHost(alice);
        assertEquals(6, room.inviteCode().length());
        assertEquals(GameStatus.WAITING_FOR_PLAYER, room.game().status());

        room.join(bob);
        assertEquals(GameStatus.IN_PROGRESS, room.game().status());
        assertEquals(PieceColor.WHITE, room.colorOf(alice.id()));
        assertEquals(PieceColor.BLACK, room.colorOf(bob.id()));
    }

    @Test
    void shouldPlayValidMovesAndRejectInvalidOnes() {
        User alice = User.create("Alice");
        User bob = User.create("Bob");
        Room room = Room.createWithHost(alice);
        room.join(bob);

        // Movimiento válido de blancas: e2 -> e4
        Move firstMove = room.playMove(alice.id(), Position.fromAlgebraic("e2"), Position.fromAlgebraic("e4"));
        assertEquals(PieceType.PAWN, firstMove.movedPiece().type());
        assertEquals(PieceColor.BLACK, room.game().currentTurn());

        // Error: blancas intentan mover dos veces seguidas
        assertThrows(DomainException.class, () ->
                room.playMove(alice.id(), Position.fromAlgebraic("d2"), Position.fromAlgebraic("d4"))
        );

        // Error: negras intentan un movimiento ilegal de alfil (c8 -> c5)
        assertThrows(DomainException.class, () ->
                room.playMove(bob.id(), Position.fromAlgebraic("c8"), Position.fromAlgebraic("c5"))
        );

        // Movimiento válido de negras: e7 -> e5
        room.playMove(bob.id(), Position.fromAlgebraic("e7"), Position.fromAlgebraic("e5"));
        assertEquals(2, room.game().moves().size());
    }

    @Test
    void shouldFinishGameWhenKingIsCaptured() {
        User alice = User.create("Alice");
        User bob = User.create("Bob");
        Room room = Room.createWithHost(alice);
        room.join(bob);

        // Mate del Pastor con captura del rey
        room.playMove(alice.id(), Position.fromAlgebraic("e2"), Position.fromAlgebraic("e4"));
        room.playMove(bob.id(), Position.fromAlgebraic("e7"), Position.fromAlgebraic("e5"));
        room.playMove(alice.id(), Position.fromAlgebraic("d1"), Position.fromAlgebraic("h5"));
        room.playMove(bob.id(), Position.fromAlgebraic("b8"), Position.fromAlgebraic("c6"));
        room.playMove(alice.id(), Position.fromAlgebraic("f1"), Position.fromAlgebraic("c4"));
        room.playMove(bob.id(), Position.fromAlgebraic("g8"), Position.fromAlgebraic("f6"));
        room.playMove(alice.id(), Position.fromAlgebraic("h5"), Position.fromAlgebraic("f7"));
        room.playMove(bob.id(), Position.fromAlgebraic("d7"), Position.fromAlgebraic("d6"));

        // Dama blanca captura al rey negro en e8
        room.playMove(alice.id(), Position.fromAlgebraic("f7"), Position.fromAlgebraic("e8"));

        assertEquals(GameStatus.FINISHED, room.game().status());
        assertTrue(room.game().winner().contains("Alice"));
    }
}