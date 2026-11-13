package ModelPackage;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * FR-END-01: players get finishing ranks in the order they bring all pieces home.
 * FR-END-02: the game is FINISHED when only one player remains, who gets the last rank.
 */
class FinishingRankTest {

    /** Seed whose steps die rolls 2, 1, 3, 1. */
    private static final long SEED = 6;

    @Test
    void threePlayersAreRankedAndLastRemainingPlayerGetsLastRank() {
        GameManager manager = seededManager(SEED, 2, 1, 3, 1);
        Map<PlayerColor, String> names = new LinkedHashMap<>();
        names.put(PlayerColor.RED, "red");
        names.put(PlayerColor.GREEN, "green");
        names.put(PlayerColor.YELLOW, "yellow");
        Game game = manager.startGame(new GameSetting(Difficulty.EASY, names));
        Board board = game.getBoard();
        Player red = game.getPlayers().get(0);
        Player green = game.getPlayers().get(1);
        Player yellow = game.getPlayers().get(2);

        oneStepFromFinishing(board, red);
        oneStepFromFinishing(board, green);

        // RED rolls 2: overshoots home, no move.
        assertEquals(2, manager.rollDice().getStepsResult());
        assertSame(green, game.getCurrentPlayer());

        // GREEN rolls 1 and finishes first.
        assertEquals(1, manager.rollDice().getStepsResult());
        manager.executeMove(manager.getLegalMoves().get(0));
        assertEquals(List.of(green), game.getFinishingOrder());
        assertEquals(GameStatus.ACTIVE, game.getStatus());
        assertFalse(manager.checkGameEnd());
        assertSame(yellow, game.getCurrentPlayer());

        // YELLOW rolls 3: no piece can leave the castle.
        assertEquals(3, manager.rollDice().getStepsResult());
        assertSame(red, game.getCurrentPlayer());

        // RED rolls 1 and finishes second; only YELLOW remains -> last rank, game over.
        assertEquals(1, manager.rollDice().getStepsResult());
        manager.executeMove(manager.getLegalMoves().get(0));

        assertEquals(List.of(green, red, yellow), game.getFinishingOrder());
        assertEquals(GameStatus.FINISHED, game.getStatus());
        assertTrue(game.isFinished());
        assertTrue(manager.checkGameEnd());
        assertThrows(IllegalStateException.class, manager::rollDice);
    }

    @Test
    void completePlayerAssignsRanksInOrderAndEndsGameWithOnePlayerLeft() {
        Player red = new Player("red", PlayerColor.RED);
        Player green = new Player("green", PlayerColor.GREEN);
        Player yellow = new Player("yellow", PlayerColor.YELLOW);
        DifficultyConfig config = DifficultyConfig.forDifficulty(Difficulty.EASY);
        Game game = new Game(config, new BoardFactory(new Random(42)).createBoard(config),
                List.of(red, green, yellow));

        game.completePlayer(yellow);
        assertEquals(List.of(yellow), game.getFinishingOrder());
        assertEquals(GameStatus.ACTIVE, game.getStatus());

        // Completing the same player again must not give a second rank.
        game.completePlayer(yellow);
        assertEquals(List.of(yellow), game.getFinishingOrder());
        assertEquals(GameStatus.ACTIVE, game.getStatus());

        game.completePlayer(red);
        assertEquals(List.of(yellow, red, green), game.getFinishingOrder());
        assertEquals(GameStatus.FINISHED, game.getStatus());
    }

    // ----- helpers -----

    /** Three pieces on the final home square, the fourth one step before it. */
    private static void oneStepFromFinishing(Board board, Player player) {
        int finalIndex = board.getRoute(player.getColor()).size() - 1;
        List<Piece> pieces = player.getPieces();
        for (int i = 0; i < 3; i++) {
            pieces.get(i).moveTo(finalIndex);
        }
        pieces.get(3).moveTo(finalIndex - 1);
    }

    private static GameManager seededManager(long seed, int... expectedRolls) {
        Random check = new Random(seed);
        for (int expected : expectedRolls) {
            assertEquals(expected, check.nextInt(GameRulesConfig.STEPS_DIE_SIDES) + 1,
                    "seed " + seed + " does not produce the expected roll sequence");
        }
        return new GameManager(new Random(seed));
    }
}
