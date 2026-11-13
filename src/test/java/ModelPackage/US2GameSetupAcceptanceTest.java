package ModelPackage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Acceptance test US 2 (WORK_PLAN §3): valid and invalid game-setup scenarios.
 * SRS: FR-SET-01, FR-SET-02, FR-SET-03, FR-SET-04.
 */
class US2GameSetupAcceptanceTest {

    private static final PlayerColor[] COLORS = PlayerColor.values();

    private static Map<PlayerColor, String> players(String... names) {
        Map<PlayerColor, String> players = new LinkedHashMap<>();
        for (int index = 0; index < names.length; index++) {
            players.put(COLORS[index], names[index]);
        }
        return players;
    }

    // ----- FR-SET-01: 2, 3 or 4 players -----

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4})
    void twoToFourPlayersAreAccepted(int count) {
        String[] names = {"Roni", "Daria", "Adi", "Alina"};
        String[] chosen = java.util.Arrays.copyOf(names, count);
        assertTrue(new GameSetting(Difficulty.EASY, players(chosen)).validate());
    }

    @Test
    void zeroOrOnePlayerIsRejected() {
        assertFalse(new GameSetting(Difficulty.EASY, players()).validate());
        assertFalse(new GameSetting(Difficulty.EASY, players("Roni")).validate());
    }

    // ----- FR-SET-02: one fixed difficulty -----

    @Test
    void chosenDifficultyStaysFixedForTheGame() {
        GameManager manager = new GameManager();
        Game game = manager.startGame(new GameSetting(Difficulty.EASY, players("Roni", "Daria")));
        assertEquals(Difficulty.EASY, game.getDifficulty());
        manager.rollDice();
        assertEquals(Difficulty.EASY, game.getDifficulty());
    }

    // ----- FR-SET-03: names 1–15 characters, unique ignoring case -----

    @Test
    void nameOfExactlyOneAndFifteenCharactersIsAccepted() {
        assertTrue(new GameSetting(Difficulty.EASY, players("R", "ABCDEFGHIJKLMNO")).validate());
    }

    @Test
    void sixteenCharacterNameIsRejected() {
        assertFalse(new GameSetting(Difficulty.EASY, players("Roni", "ABCDEFGHIJKLMNOP")).validate());
    }

    @Test
    void blankNameIsRejected() {
        assertFalse(new GameSetting(Difficulty.EASY, players("Roni", "   ")).validate());
    }

    @Test
    void namesThatDifferOnlyInCaseAreRejected() {
        assertFalse(new GameSetting(Difficulty.EASY, players("Roni", "RONI")).validate());
        assertFalse(new GameSetting(Difficulty.EASY, players("Dana", "Roni", "dAnA")).validate());
    }

    @Test
    void eachPlayerHasADifferentColor() {
        // Colours are the map keys, so a colour cannot be chosen twice.
        Game game = new GameManager().startGame(
                new GameSetting(Difficulty.EASY, players("Roni", "Daria", "Adi", "Alina")));
        assertEquals(4, game.getPlayers().stream().map(Player::getColor).distinct().count());
    }

    // ----- FR-SET-04: initial state -----

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4})
    void newGameHasFourPiecesPerPlayerInTheCastle(int count) {
        String[] names = java.util.Arrays.copyOf(new String[]{"Roni", "Daria", "Adi", "Alina"}, count);
        Game game = new GameManager().startGame(new GameSetting(Difficulty.EASY, players(names)));

        assertEquals(count, game.getPlayers().size());
        for (Player player : game.getPlayers()) {
            assertEquals(4, player.getPieces().size(), player.getName());
            assertTrue(player.getPieces().stream().allMatch(Piece::isInCastle), player.getName());
        }
    }

    @Test
    void timerStartsAtZeroAndTurnOrderFollowsEntryOrder() {
        Game game = new GameManager().startGame(
                new GameSetting(Difficulty.EASY, players("Adi", "Roni", "Alina")));

        assertEquals("00:00", game.getElapsedTime());
        assertEquals(List.of("Adi", "Roni", "Alina"),
                game.getPlayers().stream().map(Player::getName).toList());
        assertEquals("Adi", game.getCurrentPlayer().getName());
        assertEquals(GameStatus.ACTIVE, game.getStatus());
        assertEquals(TurnStatus.AWAITING_ROLL, game.getTurnStatus());
    }

    @Test
    void invalidSettingsDoNotStartAGame() {
        GameManager manager = new GameManager();
        assertThrows(IllegalArgumentException.class,
                () -> manager.startGame(new GameSetting(Difficulty.EASY, players("Roni", "roni"))));
        assertNull(manager.getActiveGame());
    }
}
