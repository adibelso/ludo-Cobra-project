package Controller;

import ModelPackage.Board;
import ModelPackage.BoardFactory;
import ModelPackage.DiceRoll;
import ModelPackage.Difficulty;
import ModelPackage.DifficultyConfig;
import ModelPackage.Game;
import ModelPackage.Move;
import ModelPackage.Player;
import ModelPackage.PlayerColor;
import ModelPackage.RollType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class DiceMoveMessageTest {
    private final DifficultyConfig config = DifficultyConfig.forDifficulty(Difficulty.EASY);
    private final Board board = new BoardFactory(new Random(42)).createBoard(config);
    private final Player red = new Player("Red", PlayerColor.RED);
    private final Player green = new Player("Green", PlayerColor.GREEN);
    private final Game game = new Game(config, board, List.of(red, green));

    @ParameterizedTest
    @CsvSource({"11, 1 square", "10, 2 squares"})
    void partialMoveUsesPathLengthInsteadOfRolledFour(int from, String distance) {
        red.getPieces().get(0).moveTo(from);
        green.getPieces().get(0).moveTo(0);
        green.getPieces().get(1).moveTo(0);
        DiceRoll roll = new DiceRoll(4, null, RollType.NORMAL);
        Move move = board.getLegalMoves(game, roll).get(0);

        assertTrue(move.isPartial());
        assertEquals("Red's piece 1 moved " + distance + " before a block.",
                GameController.diceMoveMessage("Red", 1, move));
        assertEquals(4, roll.getMovementValue());
    }

    @Test
    void directHomeEffectDoesNotChangeTheOriginalDiceMessage() {
        red.getPieces().get(0).moveTo(20);
        Move move = board.getLegalMoves(game, new DiceRoll(3, null, RollType.NORMAL)).get(0);
        board.applyMove(game, move);
        board.sendDirectHome(game, move.getPiece(), PlayerColor.RED);

        assertEquals("Red's piece 1 moved 3 squares.", GameController.diceMoveMessage("Red", 1, move));
    }

    @Test
    void exactDiceFinishIncludesDistanceAndDestination() {
        red.getPieces().get(0).moveTo(board.getRoute(PlayerColor.RED).size() - 3);
        Move move = board.getLegalMoves(game, new DiceRoll(2, null, RollType.NORMAL)).get(0);

        assertEquals("Red's piece 1 moved 2 squares to the finish.",
                GameController.diceMoveMessage("Red", 1, move));
    }
}
