package ModelPackage;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * State pattern of the turn ({@link TurnState}): each step accepts only its own player action and
 * moves the game to the right next step (SRS FR-TRN-04, FR-QST-02, FR-SUR-02).
 */
class TurnStateTest {

    @Test
    void eachStatusHasItsOwnStateObject() {
        for (TurnStatus status : TurnStatus.values()) {
            assertEquals(status, TurnState.of(status).getStatus());
            assertSame(TurnState.of(status), TurnState.of(status), "states hold no data, so one object each");
        }
    }

    @Test
    void gameStartsWaitingForARoll() {
        Setup s = new Setup(2);

        assertSame(AwaitingRollState.INSTANCE, s.game.getTurnState());
        assertEquals(TurnStatus.AWAITING_ROLL, s.game.getTurnStatus());
    }

    @Test
    void rollWithAMoveWaitsForTheMove() {
        Setup s = new Setup(2);

        s.manager.rollDice();

        assertSame(AwaitingMoveState.INSTANCE, s.game.getTurnState());
    }

    @Test
    void moveEndsTheStepAndTheNextPlayerRolls() {
        Setup s = new Setup(2);
        s.manager.rollDice();

        s.manager.executeMove(s.manager.getLegalMoves().get(0));

        assertSame(AwaitingRollState.INSTANCE, s.game.getTurnState());
        assertSame(s.game.getPlayers().get(1), s.game.getCurrentPlayer());
    }

    @Test
    void waitingForARollRejectsTheOtherActions() {
        Setup s = new Setup(2);

        assertThrows(IllegalStateException.class, () -> s.manager.executeMove(s.anyMove()));
        assertThrows(IllegalStateException.class, () -> s.manager.answerQuestion(0));
        assertThrows(IllegalStateException.class, () -> s.manager.chooseSurpriseTarget(s.piece));
        assertSame(AwaitingRollState.INSTANCE, s.game.getTurnState(), "a rejected action changes nothing");
    }

    @Test
    void waitingForAMoveRejectsASecondRoll() {
        Setup s = new Setup(2);
        s.manager.rollDice();

        assertThrows(IllegalStateException.class, s.manager::rollDice);
        assertThrows(IllegalStateException.class, () -> s.manager.answerQuestion(0));
        assertSame(AwaitingMoveState.INSTANCE, s.game.getTurnState());
    }

    @Test
    void resolvingAcceptsNoPlayerAction() {
        Setup s = new Setup(2);
        TurnState resolving = TurnState.of(TurnStatus.RESOLVING);

        assertThrows(IllegalStateException.class, () -> resolving.rollDice(s.manager, s.game));
        assertThrows(IllegalStateException.class, () -> resolving.executeMove(s.manager, s.game, s.anyMove()));
        assertThrows(IllegalStateException.class, () -> resolving.answerQuestion(s.manager, s.game, 0));
        assertThrows(IllegalStateException.class, () -> resolving.chooseSurpriseTarget(s.manager, s.game, s.piece));
    }

    @Test
    void rejectionNamesTheCurrentStep() {
        Setup s = new Setup(2);

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> s.manager.answerQuestion(0));

        assertTrue(error.getMessage().contains("AWAITING_ROLL"), error.getMessage());
    }

    private static final class Setup {
        final GameManager manager;
        final Game game;
        final Piece piece;

        /** @param dice scripted die values in order (face = value + 1) */
        Setup(int... dice) {
            manager = new GameManager(scripted(dice), new GameRulesConfig(new Random(0)), List::of);
            Map<PlayerColor, String> names = new LinkedHashMap<>();
            names.put(PlayerColor.RED, "red");
            names.put(PlayerColor.GREEN, "green");
            game = manager.startGame(new GameSetting(Difficulty.EASY, names));
            piece = game.getPlayers().get(0).getPieces().get(0);
            piece.moveTo(10);
        }

        Move anyMove() {
            return new Move(piece, piece.getPathIndex(), piece.getPathIndex() + 1, List.of(), false, false);
        }
    }

    private static Random scripted(int... values) {
        Deque<Integer> queue = new ArrayDeque<>();
        for (int value : values) {
            queue.add(value);
        }
        return new Random() {
            @Override
            public int nextInt(int bound) {
                Integer next = queue.poll();
                if (next == null || next >= bound) {
                    throw new AssertionError("unexpected roll (bound " + bound + ")");
                }
                return next;
            }
        };
    }
}
