package ModelPackage;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * FR-TRN-01: turns follow the fixed entry order and skip players who have finished.
 */
class TurnOrderTest {

    /** Seed whose steps die rolls 5, 1, 3, 2, 4. */
    private static final long SEED = 2;

    @Test
    void finishedPlayerIsSkippedInLaterTurns() {
        GameManager manager = seededManager(SEED, 5, 1, 3, 2, 4);
        Map<PlayerColor, String> names = new LinkedHashMap<>();
        names.put(PlayerColor.RED, "red");
        names.put(PlayerColor.GREEN, "green");
        names.put(PlayerColor.YELLOW, "yellow");
        Game game = manager.startGame(new GameSetting(Difficulty.EASY, names));
        Board board = game.getBoard();
        Player red = game.getPlayers().get(0);
        Player green = game.getPlayers().get(1);
        Player yellow = game.getPlayers().get(2);

        // GREEN is one step from finishing; RED and YELLOW are all in the castle.
        int greenFinal = board.getRoute(PlayerColor.GREEN).size() - 1;
        List<Piece> greenPieces = green.getPieces();
        for (int i = 0; i < 3; i++) {
            greenPieces.get(i).moveTo(greenFinal);
        }
        greenPieces.get(3).moveTo(greenFinal - 1);

        assertSame(red, game.getCurrentPlayer());
        assertEquals(5, manager.rollDice().getStepsResult());       // RED: no move
        assertSame(green, game.getCurrentPlayer());

        assertEquals(1, manager.rollDice().getStepsResult());       // GREEN finishes
        manager.executeMove(manager.getLegalMoves().get(0));
        assertEquals(List.of(green), game.getFinishingOrder());
        assertSame(yellow, game.getCurrentPlayer());

        assertEquals(3, manager.rollDice().getStepsResult());       // YELLOW: no move
        assertSame(red, game.getCurrentPlayer());

        assertEquals(2, manager.rollDice().getStepsResult());       // RED: no move
        assertSame(yellow, game.getCurrentPlayer(), "finished GREEN is skipped");

        assertEquals(4, manager.rollDice().getStepsResult());       // YELLOW: no move
        assertSame(red, game.getCurrentPlayer());
    }

    @Test
    void severalFinishedPlayersAreSkippedIncludingWrapAround() {
        Player red = new Player("red", PlayerColor.RED);
        Player green = new Player("green", PlayerColor.GREEN);
        Player yellow = new Player("yellow", PlayerColor.YELLOW);
        Player blue = new Player("blue", PlayerColor.BLUE);
        DifficultyConfig config = DifficultyConfig.forDifficulty(Difficulty.EASY);
        Game game = new Game(config, new BoardFactory(new Random(42)).createBoard(config),
                List.of(red, green, yellow, blue));

        game.completePlayer(green);
        game.completePlayer(blue);
        assertEquals(GameStatus.ACTIVE, game.getStatus());

        assertSame(red, game.getCurrentPlayer());
        game.advanceToNextPlayer();
        assertSame(yellow, game.getCurrentPlayer(), "GREEN is skipped");
        game.advanceToNextPlayer();
        assertSame(red, game.getCurrentPlayer(), "BLUE is skipped when wrapping around");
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
}
