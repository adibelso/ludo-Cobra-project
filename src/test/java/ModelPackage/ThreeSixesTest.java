package ModelPackage;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * FR-TRN-06: the third S = 6 in a row is cancelled (no move), the consecutive-sixes counter
 * resets and the turn passes to the next player.
 */
class ThreeSixesTest {

    /** Seed whose steps die rolls 6, 6, 6, 6, 6, 4. */
    private static final long SEED_FIVE_SIXES_THEN_FOUR = 5724;

    @Test
    void thirdSixIsCancelledTurnPassesAndCounterResets() {
        GameManager manager = seededManager(SEED_FIVE_SIXES_THEN_FOUR, 6, 6, 6, 6, 6, 4);
        Map<PlayerColor, String> names = new LinkedHashMap<>();
        names.put(PlayerColor.RED, "red");
        names.put(PlayerColor.GREEN, "green");
        Game game = manager.startGame(new GameSetting(Difficulty.EASY, names));
        Player red = game.getPlayers().get(0);
        Player green = game.getPlayers().get(1);

        Piece redPiece = red.getPieces().get(0);
        redPiece.moveTo(10);

        // RED: first and second 6 are played and each keeps the turn.
        assertEquals(6, manager.rollDice().getStepsResult());
        manager.executeMove(moveOf(manager, redPiece));
        assertSame(red, game.getCurrentPlayer());

        assertEquals(6, manager.rollDice().getStepsResult());
        manager.executeMove(moveOf(manager, redPiece));
        assertSame(red, game.getCurrentPlayer());
        assertEquals(22, redPiece.getPathIndex());

        // RED: third 6 in a row is cancelled; nothing moves and the turn passes.
        DiceRoll third = manager.rollDice();
        assertEquals(6, third.getStepsResult());
        assertEquals(22, redPiece.getPathIndex(), "cancelled roll must not move a piece");
        assertEquals(3, red.getPiecesInCastle().size());
        assertSame(green, game.getCurrentPlayer(), "turn passes after the third 6");
        assertEquals(TurnStatus.AWAITING_ROLL, game.getTurnStatus());
        assertNull(game.getCurrentRoll());

        // GREEN: two 6s in a row are NOT cancelled -> the counter was reset for the new turn.
        assertEquals(6, manager.rollDice().getStepsResult());
        assertEquals(TurnStatus.AWAITING_MOVE, game.getTurnStatus(), "GREEN's first 6 is usable");
        manager.executeMove(manager.getLegalMoves().get(0));
        assertSame(green, game.getCurrentPlayer());

        assertEquals(6, manager.rollDice().getStepsResult());
        assertEquals(TurnStatus.AWAITING_MOVE, game.getTurnStatus(), "GREEN's second 6 is usable");
        manager.executeMove(manager.getLegalMoves().get(0));
        assertSame(green, game.getCurrentPlayer());

        // GREEN: a non-6 ends the turn normally.
        assertEquals(4, manager.rollDice().getStepsResult());
        manager.executeMove(manager.getLegalMoves().get(0));
        assertSame(red, game.getCurrentPlayer());
    }

    // ----- helpers -----

    private static GameManager seededManager(long seed, int... expectedRolls) {
        Random check = new Random(seed);
        for (int expected : expectedRolls) {
            assertEquals(expected, check.nextInt(GameRulesConfig.STEPS_DIE_SIDES) + 1,
                    "seed " + seed + " does not produce the expected roll sequence");
        }
        return new GameManager(new Random(seed));
    }

    private static Move moveOf(GameManager manager, Piece piece) {
        return manager.getLegalMoves().stream()
                .filter(move -> move.getPiece() == piece)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no legal move for the piece"));
    }
}
