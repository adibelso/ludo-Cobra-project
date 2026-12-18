
package ModelPackage;

import org.junit.jupiter.api.Test;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GameSettingTest {

    private Map<PlayerColor, String> validPlayers() {
        Map<PlayerColor, String> players = new LinkedHashMap<>();
        players.put(PlayerColor.RED, "Alina");
        players.put(PlayerColor.BLUE, "Daria");
        return players;
    }

    @Test
    void validSettingsShouldPass() {
        GameSetting settings =
                new GameSetting(Difficulty.EASY, validPlayers());

        assertTrue(settings.validate());
        assertEquals(2, settings.getPlayerCount());
    }

    @Test
    void onePlayerShouldFail() {
        Map<PlayerColor, String> players =
                Map.of(PlayerColor.RED, "Alina");

        GameSetting settings =
                new GameSetting(Difficulty.EASY, players);

        assertFalse(settings.validate());
    }

    @Test
    void missingDifficultyShouldFail() {
        GameSetting settings =
                new GameSetting(null, validPlayers());

        assertFalse(settings.validate());
    }

    @Test
    void emptyNameShouldFail() {
        Map<PlayerColor, String> players = validPlayers();
        players.put(PlayerColor.BLUE, " ");

        GameSetting settings =
                new GameSetting(Difficulty.EASY, players);

        assertFalse(settings.validate());
    }

    @Test
    void longNameShouldFail() {
        Map<PlayerColor, String> players = validPlayers();
        players.put(PlayerColor.BLUE, "ABCDEFGHIJKLMNOP");

        GameSetting settings =
                new GameSetting(Difficulty.EASY, players);

        assertFalse(settings.validate());
    }

    @Test
    void nameLimitCountsUnicodeCharactersLikeTheSetupForm() {
        Map<PlayerColor, String> players = validPlayers();
        String name = "A".repeat(14) + "🎲";
        players.put(PlayerColor.BLUE, name);
        assertTrue(new GameSetting(Difficulty.EASY, players).validate());
        players.put(PlayerColor.BLUE, name + "B");
        assertFalse(new GameSetting(Difficulty.EASY, players).validate());
    }

    @Test
    void duplicateNamesShouldFail() {
        Map<PlayerColor, String> players = validPlayers();
        players.put(PlayerColor.BLUE, "ALINA");

        GameSetting settings =
                new GameSetting(Difficulty.EASY, players);

        assertFalse(settings.validate());
    }

    @Test
    void playerOrderShouldBePreserved() {
        Map<PlayerColor, String> players = new LinkedHashMap<>();
        players.put(PlayerColor.BLUE, "Daria");
        players.put(PlayerColor.RED, "Alina");

        GameSetting settings =
                new GameSetting(Difficulty.EASY, players);

        assertEquals(
                PlayerColor.BLUE,
                settings.getPlayerNamesByColor()
                        .keySet().iterator().next()
        );
    }
}
