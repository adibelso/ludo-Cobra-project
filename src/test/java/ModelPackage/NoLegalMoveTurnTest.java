
package ModelPackage;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class NoLegalMoveTurnTest {

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5})
    void turnPassesWhenAllPiecesAreInCastle(int steps) {

        // Force the steps die to return the specified value.
        Random fixedRandom = new Random() {
            @Override
            public int nextInt(int bound) {
                return steps - 1;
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

        // All pieces initially start inside their castles.
        assertTrue(firstPlayer.getPieces().stream()
                .allMatch(Piece::isInCastle));

        // Roll a value between 1 and 5.
        DiceRoll roll = manager.rollDice();

        assertEquals(steps, roll.getStepsResult());

        // No legal move exists, so the turn passes.
        assertSame(secondPlayer, game.getCurrentPlayer());
        assertEquals(TurnStatus.AWAITING_ROLL,
                     game.getTurnStatus());
        assertNull(game.getCurrentRoll());

        // All pieces remain in their castles.
        assertTrue(game.getPlayers().stream()
                .flatMap(p -> p.getPieces().stream())
                .allMatch(Piece::isInCastle));
    }
}
