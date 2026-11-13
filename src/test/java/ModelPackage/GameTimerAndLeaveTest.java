package ModelPackage;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** FR-BRD-05 (game time) and FR-NAV-04 (leaving an unfinished game). */
class GameTimerAndLeaveTest {

    private static Game newGame(GameManager manager) {
        Map<PlayerColor, String> players = new LinkedHashMap<>();
        players.put(PlayerColor.RED, "Roni");
        players.put(PlayerColor.BLUE, "Daria");
        return manager.startGame(new GameSetting(Difficulty.EASY, players));
    }

    @Test
    void newGameStartsAtZero() {
        assertEquals("00:00", newGame(new GameManager()).getElapsedTime());
    }

    @Test
    void elapsedTimeIsShownAsMinutesAndSeconds() {
        Game game = newGame(new GameManager());
        for (int second = 0; second < 75; second++) {
            game.tick();
        }
        assertEquals("01:15", game.getElapsedTime());
    }

    @Test
    void minutesKeepCountingAfterOneHour() {
        Game game = newGame(new GameManager());
        for (int second = 0; second < 61 * 60 + 5; second++) {
            game.tick();
        }
        assertEquals("61:05", game.getElapsedTime());
    }

    @Test
    void abandonedGameIsNoLongerActiveAndTimeStops() {
        GameManager manager = new GameManager();
        Game game = newGame(manager);
        game.tick();

        manager.abandonGame();
        game.tick();

        assertEquals(GameStatus.ABANDONED, game.getStatus());
        assertNull(manager.getActiveGame());
        assertFalse(manager.checkGameEnd());
        assertEquals("00:01", game.getElapsedTime());
        assertThrows(IllegalStateException.class, manager::rollDice);
    }

    @Test
    void abandonWithoutActiveGameDoesNothing() {
        GameManager manager = new GameManager();
        assertDoesNotThrow(manager::abandonGame);
        assertNull(manager.getActiveGame());
    }
}
