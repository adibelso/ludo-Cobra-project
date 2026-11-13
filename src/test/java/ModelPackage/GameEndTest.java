
package ModelPackage;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class GameEndTest {

    @Test
    void lastPieceReachingHomeEndsGameAndDisablesGameplay() {

        // Force the steps die to roll 1.
        Random fixedRandom = new Random() {
            @Override
            public int nextInt(int bound) {
                return 0;
            }
        };

        GameManager manager = new GameManager(fixedRandom);

        Map<PlayerColor, String> players = new LinkedHashMap<>();
        players.put(PlayerColor.RED, "Alina");
        players.put(PlayerColor.GREEN, "Daria");

        Game game = manager.startGame(
                new GameSetting(Difficulty.EASY, players)
        );

        Player firstPlayer = game.getCurrentPlayer();
        Player secondPlayer = game.getPlayers().get(1);

        Board board = game.getBoard();

        int homeIndex =
                board.getRoute(PlayerColor.RED).size() - 1;

        // Three pieces have already reached home.
        List<Piece> pieces = firstPlayer.getPieces();

        for (int i = 0; i < 3; i++) {
            pieces.get(i).moveTo(homeIndex);
        }

        // Fourth piece is one step away.
        Piece lastPiece = pieces.get(3);
        lastPiece.moveTo(homeIndex - 1);

        assertFalse(manager.checkGameEnd());

        // Roll 1 and execute the final move.
        DiceRoll roll = manager.rollDice();

        assertEquals(1, roll.getStepsResult());

        List<Move> legalMoves = manager.getLegalMoves();

        assertEquals(1, legalMoves.size());
        assertSame(lastPiece, legalMoves.get(0).getPiece());

        manager.executeMove(legalMoves.get(0));

        // Verify the game has finished.
        assertTrue(lastPiece.isFinished(board, PlayerColor.RED));
        assertTrue(manager.checkGameEnd());
        assertEquals(GameStatus.FINISHED, game.getStatus());

        // Verify the finishing order.
        assertEquals(
                List.of(firstPlayer, secondPlayer),
                game.getFinishingOrder()
        );

        // Dice rolling must be disabled.
        assertThrows(
                IllegalStateException.class,
                manager::rollDice
        );

        // The turn state must not change after game completion.
        TurnStatus finalTurnStatus = game.getTurnStatus();
        DiceRoll finalRoll = game.getCurrentRoll();

        assertThrows(
                IllegalStateException.class,
                manager::nextTurn
        );

        assertEquals(GameStatus.FINISHED, game.getStatus());
        assertEquals(finalTurnStatus, game.getTurnStatus());
        assertSame(finalRoll, game.getCurrentRoll());
    }
}
