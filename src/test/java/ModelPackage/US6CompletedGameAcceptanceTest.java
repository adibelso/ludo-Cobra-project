package ModelPackage;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Acceptance test US 6 (WORK_PLAN §3): an end-to-end completed game, played through
 * GameManager exactly as the GUI does (roll, then pick an offered move).
 * SRS: FR-END-01, FR-END-02, FR-END-03 (Model part), FR-TRN-01, FR-TRN-04.
 * FR-END-04 (results screen) is checked manually.
 */
class US6CompletedGameAcceptanceTest {

    private static final int MAX_ACTIONS = 200_000;

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4})
    void fullGameEndsWithEveryPlayerRankedOnce(int playerCount) {
        Map<PlayerColor, String> settings = new LinkedHashMap<>();
        String[] names = {"Roni", "Daria", "Adi", "Alina"};
        for (int index = 0; index < playerCount; index++) {
            settings.put(PlayerColor.values()[index], names[index]);
        }
        GameManager manager = new GameManager(new Random(playerCount));
        Game game = manager.startGame(new GameSetting(Difficulty.EASY, settings));
        Random choice = new Random(99);

        int actions = 0;
        while (!game.isFinished()) {
            assertTrue(++actions < MAX_ACTIONS, "game did not finish");
            if (game.getTurnStatus() == TurnStatus.AWAITING_ROLL) {
                manager.rollDice();
            } else {
                List<Move> moves = manager.getLegalMoves();
                assertFalse(moves.isEmpty(), "AWAITING_MOVE must offer at least one move");
                manager.executeMove(moves.get(choice.nextInt(moves.size())));
            }
            game.tick();
        }

        // FR-END-01 / FR-END-02: every player ranked exactly once.
        List<Player> ranking = game.getFinishingOrder();
        assertEquals(playerCount, ranking.size());
        assertEquals(playerCount, new HashSet<>(ranking).size());
        assertTrue(manager.checkGameEnd());
        assertEquals(GameStatus.FINISHED, game.getStatus());

        // Everyone but the last player brought all four pieces home.
        for (int rank = 0; rank < playerCount - 1; rank++) {
            assertTrue(ranking.get(rank).hasFinished(game.getBoard()), "rank " + (rank + 1));
        }
        assertFalse(ranking.get(playerCount - 1).hasFinished(game.getBoard()), "last player loses");

        // FR-END-03: gameplay and the timer stop.
        String finalTime = game.getElapsedTime();
        game.tick();
        assertEquals(finalTime, game.getElapsedTime());
        assertThrows(IllegalStateException.class, manager::rollDice);
    }
}
