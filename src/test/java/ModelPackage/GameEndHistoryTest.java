package ModelPackage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit and integration tests for saving a game at its end: {@link GameManager#finishGame()}
 * (SRS FR-END-03, FR-HIS-01, FR-HIS-02, NFR-REL-03).
 *
 * <p>Test design (Lecture 7, Practice 5):</p>
 * <ul>
 *   <li>Stub: {@link HistoryStub} replaces {@code SysData.appendGameRecord}. It records every
 *       saved game, or fails on demand, so these tests never write the user's files.</li>
 *   <li>Driver: each test drives the Model like the Controller does: start a game, roll, move,
 *       and call {@code finishGame()}.</li>
 *   <li>Branches of {@code finishGame()} (white box): no game, game not finished, game already
 *       saved, normal save, and save failure are each covered by at least one test.</li>
 *   <li>TC-END-12 is an integration test with the real SysData on a temporary folder.</li>
 * </ul>
 *
 * <p>Owner: Daria Glikman &middot; created 11.12.2026 &middot; iteration 3.</p>
 */
class GameEndHistoryTest {

    /** Stub for the history file: keeps the saved records, or fails when asked to. */
    private static final class HistoryStub implements Consumer<GameRecord> {
        final List<GameRecord> saved = new ArrayList<>();
        boolean failNextSave;

        @Override
        public void accept(GameRecord record) {
            if (failNextSave) {
                failNextSave = false;
                throw new IllegalStateException("The game could not be saved to history: disk full");
            }
            saved.add(record);
        }
    }

    /** Every die roll is 1, so the last piece of the current player moves one square home. */
    private static final Random ROLL_ONE = new Random() {
        @Override
        public int nextInt(int bound) {
            return 0;
        }
    };

    @TempDir
    Path folder;

    private HistoryStub history;
    private GameManager manager;

    @BeforeEach
    void setUp() {
        history = new HistoryStub();
        manager = new GameManager(ROLL_ONE, new GameRulesConfig(), List::of, history);
    }

    // ----- drivers -----

    private static Map<PlayerColor, String> players(String... names) {
        PlayerColor[] colors = {PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE};
        Map<PlayerColor, String> map = new LinkedHashMap<>();
        for (int i = 0; i < names.length; i++) {
            map.put(colors[i], names[i]);
        }
        return map;
    }

    /**
     * Starts an Easy game, lets {@code seconds} pass, and plays it to the end: the first
     * {@code finishers} players each have three pieces home and the fourth one square before home,
     * and finish in turn order with a roll of 1.
     */
    private Game playToTheEnd(int finishers, long seconds, String... names) {
        Game game = manager.startGame(new GameSetting(Difficulty.EASY, players(names)));
        for (int s = 0; s < seconds; s++) {
            game.tick();
        }
        for (int p = 0; p < finishers; p++) {
            Player player = game.getPlayers().get(p);
            int home = game.getBoard().getRoute(player.getColor()).size() - 1;
            for (int i = 0; i < 3; i++) {
                player.getPieces().get(i).moveTo(home);
            }
            player.getPieces().get(3).moveTo(home - 1);
        }
        while (game.getStatus() == GameStatus.ACTIVE) {
            manager.rollDice();
            manager.executeMove(manager.getLegalMoves().get(0));
        }
        return game;
    }

    // ----- normal operation -----

    @Test
    @DisplayName("TC-END-01: a finished game is saved once, with the finishing order (FR-HIS-01)")
    void finishedGameIsSavedWithTheFinishingOrder() {
        playToTheEnd(1, 0, "Noa", "Itay");

        GameRecord record = manager.finishGame();

        assertEquals(List.of(record), history.saved, "exactly one record must be saved");
        assertEquals(List.of("Noa", "Itay"), record.getRankedPlayerNames());
        assertEquals(Difficulty.EASY, record.getDifficulty());
    }

    @Test
    @DisplayName("TC-END-02: the saved duration is the game time when the game ended")
    void savedDurationIsTheGameTime() {
        playToTheEnd(1, 754, "Noa", "Itay");          // 12 min 34 s

        GameRecord record = manager.finishGame();

        assertEquals(754, record.getDurationSeconds());
        assertTrue(record.toCsvRow().endsWith(",00:12:34"), "duration in HH:MM:SS: " + record.toCsvRow());
    }

    @Test
    @DisplayName("TC-END-03: a 2-player game leaves the 3rd and 4th places empty (FR-HIS-01)")
    void unusedPlacesStayEmpty() {
        playToTheEnd(1, 0, "Noa", "Itay");

        String[] fields = manager.finishGame().toCsvRow().split(",", -1);

        assertEquals(8, fields.length);
        assertEquals("Noa", fields[3]);
        assertEquals("Itay", fields[4]);
        assertEquals("", fields[5], "3rd place must be empty");
        assertEquals("", fields[6], "4th place must be empty");
    }

    @Test
    @DisplayName("TC-END-04: a 4-player game records all four places in order")
    void fourPlayerGameRecordsAllPlaces() {
        playToTheEnd(3, 0, "Noa", "Itay", "Maya", "Dan");

        GameRecord record = manager.finishGame();

        assertEquals(List.of("Noa", "Itay", "Maya", "Dan"), record.getRankedPlayerNames());
    }

    @Test
    @DisplayName("TC-END-05: calling finishGame again does not save the game twice")
    void secondCallDoesNotSaveAgain() {
        playToTheEnd(1, 0, "Noa", "Itay");
        GameRecord first = manager.finishGame();

        GameRecord second = manager.finishGame();

        assertSame(first, second);
        assertEquals(1, history.saved.size());
    }

    @Test
    @DisplayName("TC-END-06: each new game is saved as a new record (FR-HIS-02)")
    void everyGameGetsItsOwnRecord() {
        playToTheEnd(1, 0, "Noa", "Itay");
        manager.finishGame();
        playToTheEnd(1, 0, "Maya", "Dan");

        manager.finishGame();

        assertEquals(2, history.saved.size());
        assertEquals(List.of("Maya", "Dan"), history.saved.get(1).getRankedPlayerNames());
    }

    // ----- games that must not be saved (FR-HIS-02) -----

    @Test
    @DisplayName("TC-END-07: with no game, nothing is saved")
    void noGameIsNotSaved() {
        assertThrows(IllegalStateException.class, manager::finishGame);
        assertEquals(List.of(), history.saved);
    }

    @Test
    @DisplayName("TC-END-08: a game that is still running is not saved (FR-HIS-02)")
    void runningGameIsNotSaved() {
        manager.startGame(new GameSetting(Difficulty.EASY, players("Noa", "Itay")));

        assertThrows(IllegalStateException.class, manager::finishGame);
        assertEquals(List.of(), history.saved);
    }

    @Test
    @DisplayName("TC-END-09: a game left before the end is not saved (FR-HIS-02, FR-NAV-04)")
    void abandonedGameIsNotSaved() {
        manager.startGame(new GameSetting(Difficulty.EASY, players("Noa", "Itay")));
        manager.abandonGame();

        assertThrows(IllegalStateException.class, manager::finishGame);
        assertEquals(List.of(), history.saved);
    }

    // ----- save failure (FR-END-03, NFR-REL-03) -----

    @Test
    @DisplayName("TC-END-10: a failed save gives the message and keeps the finished game (FR-END-03)")
    void failedSaveKeepsTheResults() {
        Game game = playToTheEnd(1, 0, "Noa", "Itay");
        history.failNextSave = true;

        IllegalStateException error = assertThrows(IllegalStateException.class, manager::finishGame);

        assertTrue(error.getMessage().startsWith("The game could not be saved to history"),
                "the Controller shows this message: " + error.getMessage());
        assertEquals(GameStatus.FINISHED, game.getStatus(), "the results must still be available");
        assertEquals(List.of(game.getPlayers().get(0), game.getPlayers().get(1)), game.getFinishingOrder());
        assertEquals(List.of(), history.saved);
    }

    @Test
    @DisplayName("TC-END-11: after a failed save, a second attempt can still save the game")
    void saveCanBeRetriedAfterAFailure() {
        playToTheEnd(1, 0, "Noa", "Itay");
        history.failNextSave = true;
        assertThrows(IllegalStateException.class, manager::finishGame);

        GameRecord record = manager.finishGame();

        assertEquals(List.of(record), history.saved);
    }

    // ----- integration with SysData -----

    @Test
    @DisplayName("TC-END-12: integration: the finished game is written to history.csv and read back")
    void finishedGameIsWrittenAndReadBack() {
        SysData data = new SysData(folder);
        manager = new GameManager(ROLL_ONE, new GameRulesConfig(), List::of, data::appendGameRecord);
        playToTheEnd(1, 65, "Noa", "Itay");

        manager.finishGame();

        List<GameRecord> saved = data.loadHistory();
        assertEquals(1, saved.size());
        assertEquals(List.of("Noa", "Itay"), saved.get(0).getRankedPlayerNames());
        assertEquals(65, saved.get(0).getDurationSeconds());
    }

    @Test
    @DisplayName("TC-END-13: a null history writer is rejected")
    void nullHistoryWriterIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new GameManager(ROLL_ONE, new GameRulesConfig(), List::of, null));
    }
}
