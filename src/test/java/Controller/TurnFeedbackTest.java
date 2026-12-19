package Controller;

import ModelPackage.DiceRoll;
import ModelPackage.Difficulty;
import ModelPackage.Game;
import ModelPackage.GameManager;
import ModelPackage.GameSetting;
import ModelPackage.Player;
import ModelPackage.PlayerColor;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** Presentation decisions after real model rolls, independent of the JavaFX event loop. */
class TurnFeedbackTest {
    private GameManager manager;
    private Game game;
    private Player roller;

    private void start(Difficulty difficulty, int steps) {
        manager = new GameManager(new Random() {
            @Override public int nextInt(int bound) {
                return bound == 6 ? steps - 1 : 0;
            }
        });
        var names = new LinkedHashMap<PlayerColor, String>();
        names.put(PlayerColor.RED, "Noa");
        names.put(PlayerColor.GREEN, "Itay");
        game = manager.startGame(new GameSetting(difficulty, names));
        roller = game.getCurrentPlayer();
    }

    @Test
    void castlePassRetainsRollerEvenWhenOpponentSkips() {
        start(Difficulty.EASY, 4);
        game.getPlayers().get(1).markSkipNextTurn();
        DiceRoll roll = manager.rollDice();
        assertSame(roller, game.getCurrentPlayer());
        assertTrue(GameController.requiresConfirmation(game));
        String message = GameController.rollMessage(game, roller, roll);
        assertTrue(message.contains("Noa rolled S = 4"));
        assertTrue(message.contains("castle need a 6"));
    }

    @Test
    void zeroSharedMovementRequiresConfirmationAfterPass() {
        start(Difficulty.MEDIUM, 4);
        roller.getPieces().forEach(piece -> piece.moveTo(10));
        DiceRoll roll = manager.rollDice();
        assertNotSame(roller, game.getCurrentPlayer());
        assertTrue(GameController.requiresConfirmation(game));
        String message = GameController.rollMessage(game, roller, roll);
        assertTrue(message.contains("Noa rolled S = 4, N = 1"));
        assertTrue(message.contains("movement is zero"));
    }

    @Test
    void zeroMovementCannotSkipSingleHomeLaneMove() {
        start(Difficulty.MEDIUM, 4);
        roller.getPieces().get(0).moveTo(game.getBoard().getRoute(PlayerColor.RED).size() - 6);
        assertEquals(0, manager.rollDice().getMovementValue());
        assertEquals(1, manager.getLegalMoves().size());
        assertFalse(GameController.requiresConfirmation(game));
    }

    @Test
    void zeroMovementCannotSkipCastleExitOnSix() {
        start(Difficulty.MEDIUM, 6);
        assertEquals(0, manager.rollDice().getMovementValue());
        assertEquals(4, manager.getLegalMoves().size());
        assertFalse(GameController.requiresConfirmation(game));
    }

    @Test
    void twoExtraRollsNeedNoConfirmationButCancelledThirdSixDoes() {
        start(Difficulty.MEDIUM, 6);
        roller.getPieces().forEach(piece -> piece.moveTo(10));
        for (int i = 0; i < 2; i++) {
            manager.rollDice();
            assertTrue(manager.getLegalMoves().isEmpty());
            assertFalse(GameController.requiresConfirmation(game));
        }
        DiceRoll third = manager.rollDice();
        assertTrue(GameController.requiresConfirmation(game));
        assertTrue(GameController.rollMessage(game, roller, third).contains("cancelled"));
    }

    @Test
    void adjacentBlockExplainsPassWhilePartialMoveStillRequiresSelection() {
        for (int index : new int[]{11, 12}) {
            start(Difficulty.EASY, 4);
            roller.getPieces().get(0).moveTo(index);
            game.getPlayers().get(1).getPieces().subList(0, 2).forEach(piece -> piece.moveTo(0));
            DiceRoll roll = manager.rollDice();
            if (index == 11) {
                assertTrue(manager.getLegalMoves().get(0).isPartial());
                assertFalse(GameController.requiresConfirmation(game));
            } else {
                assertTrue(GameController.requiresConfirmation(game));
                assertTrue(GameController.rollMessage(game, roller, roll).contains("double block"));
            }
        }
    }
}
