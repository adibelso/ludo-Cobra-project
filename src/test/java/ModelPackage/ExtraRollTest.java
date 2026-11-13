package ModelPackage;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * FR-TRN-05: S = 6 gives the same player another roll after the move;
 * a capture or reaching home does not.
 */
class ExtraRollTest {

    /** Seed whose steps die rolls 6, 3. */
    private static final long SEED_SIX_THEN_THREE = 19;
    /** Seed whose steps die rolls 3. */
    private static final long SEED_THREE = 3;
    /** Seed whose steps die rolls 2. */
    private static final long SEED_TWO = 6;
    /** Seed whose steps die rolls 6. */
    private static final long SEED_SIX = 5;

    @Test
    void sixGivesAnotherRollAfterTheMoveAndNonSixPassesTheTurn() {
        GameManager manager = seededManager(SEED_SIX_THEN_THREE, 6, 3);
        Game game = manager.startGame(settings(PlayerColor.RED, PlayerColor.GREEN));
        Player red = game.getPlayers().get(0);
        Player green = game.getPlayers().get(1);
        Piece piece = red.getPieces().get(0);
        piece.moveTo(10);

        assertEquals(6, manager.rollDice().getStepsResult());
        manager.executeMove(moveOf(manager, piece));

        assertEquals(16, piece.getPathIndex());
        assertSame(red, game.getCurrentPlayer(), "S = 6 keeps the turn");
        assertEquals(TurnStatus.AWAITING_ROLL, game.getTurnStatus());

        assertEquals(3, manager.rollDice().getStepsResult());
        manager.executeMove(moveOf(manager, piece));

        assertEquals(19, piece.getPathIndex());
        assertSame(green, game.getCurrentPlayer(), "S != 6 passes the turn");
        assertEquals(TurnStatus.AWAITING_ROLL, game.getTurnStatus());
    }

    @Test
    void captureDoesNotGiveAnotherRoll() {
        GameManager manager = seededManager(SEED_THREE, 3);
        Game game = manager.startGame(settings(PlayerColor.RED, PlayerColor.GREEN));
        Board board = game.getBoard();
        Player red = game.getPlayers().get(0);
        Player green = game.getPlayers().get(1);

        // Find a red route index whose target 3 steps ahead is unprotected and on GREEN's route.
        int from = -1;
        int greenIndex = -1;
        for (int index = 1; index + 3 < board.getRoute(PlayerColor.RED).size(); index++) {
            Square target = board.getSquareAt(PlayerColor.RED, index + 3);
            int onGreen = board.getRoute(PlayerColor.GREEN).indexOf(target.getId());
            if (!target.isProtected() && onGreen >= 0) {
                from = index;
                greenIndex = onGreen;
                break;
            }
        }
        assertTrue(from >= 0, "test board must contain an unprotected shared square");

        Piece mover = red.getPieces().get(0);
        Piece victim = green.getPieces().get(0);
        mover.moveTo(from);
        victim.moveTo(greenIndex);

        assertEquals(3, manager.rollDice().getStepsResult());
        manager.executeMove(moveOf(manager, mover));

        assertTrue(victim.isInCastle(), "opponent piece was captured");
        assertSame(green, game.getCurrentPlayer(), "capture must not grant an extra roll");
        assertEquals(TurnStatus.AWAITING_ROLL, game.getTurnStatus());
    }

    @Test
    void reachingHomeDoesNotGiveAnotherRoll() {
        GameManager manager = seededManager(SEED_TWO, 2);
        Game game = manager.startGame(settings(PlayerColor.RED, PlayerColor.GREEN));
        Board board = game.getBoard();
        Player red = game.getPlayers().get(0);
        Player green = game.getPlayers().get(1);
        int finalIndex = board.getRoute(PlayerColor.RED).size() - 1;

        Piece piece = red.getPieces().get(0);
        piece.moveTo(finalIndex - 2);

        assertEquals(2, manager.rollDice().getStepsResult());
        manager.executeMove(moveOf(manager, piece));

        assertTrue(piece.isFinished(board, PlayerColor.RED));
        assertFalse(red.hasFinished(board));
        assertSame(green, game.getCurrentPlayer(), "reaching home must not grant an extra roll");
        assertEquals(TurnStatus.AWAITING_ROLL, game.getTurnStatus());
    }

    @Test
    void playerWhoFinishesWithASixDoesNotRollAgain() {
        GameManager manager = seededManager(SEED_SIX, 6);
        Game game = manager.startGame(
                settings(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW));
        Board board = game.getBoard();
        Player red = game.getPlayers().get(0);
        Player green = game.getPlayers().get(1);
        int finalIndex = board.getRoute(PlayerColor.RED).size() - 1;

        List<Piece> pieces = red.getPieces();
        for (int i = 0; i < 3; i++) {
            pieces.get(i).moveTo(finalIndex);
        }
        Piece last = pieces.get(3);
        last.moveTo(finalIndex - 6);

        assertEquals(6, manager.rollDice().getStepsResult());
        manager.executeMove(moveOf(manager, last));

        assertTrue(red.hasFinished(board));
        assertEquals(GameStatus.ACTIVE, game.getStatus());
        assertSame(green, game.getCurrentPlayer(), "finished player is not given the S = 6 extra roll");
        assertEquals(TurnStatus.AWAITING_ROLL, game.getTurnStatus());
    }

    // ----- helpers -----

    /** Manager whose steps die uses Random(seed); verifies the seed really produces the expected rolls. */
    private static GameManager seededManager(long seed, int... expectedRolls) {
        Random check = new Random(seed);
        for (int expected : expectedRolls) {
            assertEquals(expected, check.nextInt(GameRulesConfig.STEPS_DIE_SIDES) + 1,
                    "seed " + seed + " does not produce the expected roll sequence");
        }
        return new GameManager(new Random(seed));
    }

    private static GameSetting settings(PlayerColor... colors) {
        Map<PlayerColor, String> players = new LinkedHashMap<>();
        for (PlayerColor color : colors) {
            players.put(color, color.name().toLowerCase());
        }
        return new GameSetting(Difficulty.EASY, players);
    }

    private static Move moveOf(GameManager manager, Piece piece) {
        return manager.getLegalMoves().stream()
                .filter(move -> move.getPiece() == piece)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no legal move for the piece"));
    }
}
