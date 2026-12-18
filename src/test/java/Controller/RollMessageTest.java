package Controller;

import ModelPackage.DiceRoll;
import ModelPackage.Difficulty;
import ModelPackage.Game;
import ModelPackage.GameManager;
import ModelPackage.GameSetting;
import ModelPackage.Piece;
import ModelPackage.Player;
import ModelPackage.PlayerColor;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class RollMessageTest {
    // Same sequence as ThreeSixesTest: five sixes followed by a four.
    private final GameManager manager = new GameManager(new Random(5724));

    private Game startGame() {
        Map<PlayerColor, String> names = new LinkedHashMap<>();
        names.put(PlayerColor.RED, "Red");
        names.put(PlayerColor.GREEN, "Green");
        return manager.startGame(new GameSetting(Difficulty.EASY, names));
    }

    @Test
    void thirdSixIsReportedAsCancelledEvenWhenOnlyOpponentSkips() {
        Game game = startGame();
        Player red = game.getCurrentPlayer();
        Player green = game.getPlayers().get(1);
        Piece piece = red.getPieces().get(0);
        piece.moveTo(10);
        green.markSkipNextTurn();
        for (int i = 0; i < 2; i++) {
            assertTrue(manager.rollDice().isSix());
            manager.executeMove(manager.getLegalMoves().stream()
                    .filter(move -> move.getPiece() == piece).findFirst().orElseThrow());
        }

        DiceRoll third = manager.rollDice();
        assertTrue(third.isSix());
        assertSame(red, game.getCurrentPlayer());
        assertNull(game.getCurrentRoll());
        assertFalse(green.isSkippingNextTurn());
        assertEquals(22, piece.getPathIndex());
        String message = GameController.rollMessage(game, red, third);
        assertTrue(message.contains("cancelled"), message);
        assertTrue(message.endsWith("Red plays next."), message);

        assertTrue(manager.rollDice().isSix());
        assertFalse(manager.getLegalMoves().isEmpty(), "The new turn starts a fresh sequence");
    }

    @Test
    void sixWithAllPiecesOneStepFromHomeReallyEarnsAnotherRoll() {
        Game game = startGame();
        Player red = game.getCurrentPlayer();
        int finish = game.getBoard().getRoute(PlayerColor.RED).size() - 1;
        red.getPieces().forEach(piece -> piece.moveTo(finish - 1));

        DiceRoll roll = manager.rollDice();

        assertTrue(roll.isSix());
        assertTrue(manager.getLegalMoves().isEmpty());
        assertSame(red, game.getCurrentPlayer());
        assertTrue(GameController.rollMessage(game, red, roll).contains("earns another roll"));
    }
}
