package ModelPackage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameRecordTest {
    private static final String PREFIX = "G1,EASY,2026-12-11 10:00:00,";
    private static final String TWO_PLAYER_ROW = PREFIX + "Noa,Itay,,,00:12:41";
    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu;HH:mm:ss", Locale.ROOT);

    @Test
    void capturesExistingIdDifficultyAndFinishOrderWithTwoPlayers() {
        Game game = newGame(Difficulty.MEDIUM, "Noa", "Itay");
        finish(game, 1);

        String[] fields = GameRecord.fromGame(game).toCsvRow().split(",", -1);

        assertEquals(List.of(game.getGameId(), "medium", fields[2], "Itay", "Noa", "", "", "00:00:00"),
                List.of(fields));
    }

    @Test
    void capturesTimestampDuringRecordCreation() {
        Game game = newGame(Difficulty.EASY, "Noa", "Itay");
        finish(game, 0);

        LocalDateTime before = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        String timestamp = GameRecord.fromGame(game).toCsvRow().split(",", -1)[2];
        LocalDateTime after = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);

        LocalDateTime recorded = LocalDateTime.parse(timestamp, TIMESTAMP_FORMAT);
        assertTrue(!recorded.isBefore(before) && !recorded.isAfter(after));
    }

    @Test
    void capturesThreeRanksAndLeavesOnlyFourthEmpty() {
        Game game = newGame(Difficulty.EASY, "Noa", "Itay", "Maya");
        finish(game, 2, 0);

        assertTrue(GameRecord.fromGame(game).toCsvRow().endsWith(",Maya,Noa,Itay,,00:00:00"));
    }

    @Test
    void capturesFourRanksAndActualDurationOverOneHour() {
        Game game = newGame(Difficulty.HARD, "Noa", "Itay", "Maya", "Dan");
        for (int second = 0; second < 3661; second++) {
            game.tick();
        }
        finish(game, 3, 1, 0);
        game.tick();

        assertTrue(GameRecord.fromGame(game).toCsvRow().endsWith(",Dan,Itay,Noa,Maya,01:01:01"));
    }

    @Test
    void rejectsActiveGameEvenAfterSomeoneFinishes() {
        Game game = newGame(Difficulty.EASY, "Noa", "Itay", "Maya");
        finish(game, 0);

        assertThrows(IllegalArgumentException.class, () -> GameRecord.fromGame(game));
    }

    @Test
    void rejectsAbandonedGame() {
        Game game = newGame(Difficulty.EASY, "Noa", "Itay");
        game.abandon();

        assertThrows(IllegalArgumentException.class, () -> GameRecord.fromGame(game));
    }

    @Test
    void rejectsMissingGame() {
        assertThrows(IllegalArgumentException.class, () -> GameRecord.fromGame(null));
    }

    @Test
    void rejectsGameWithNameIncompatibleWithSingleLineStorage() {
        Game game = newGame(Difficulty.EASY, "Noa\nCohen", "Itay");
        finish(game, 0);

        assertThrows(IllegalArgumentException.class, () -> GameRecord.fromGame(game));
    }

    @Test
    void readsCourseExampleAndWritesItsTimestampFormat() {
        GameRecord example = GameRecord.fromCsvRow("1,hard,19/10/2026;12:01:00 ,Mor,Noy,Safa,Muhammed,01:05:04");
        assertEquals(LocalDateTime.of(2026, 10, 19, 12, 1), example.getTimestamp());
        assertEquals(Difficulty.HARD, example.getDifficulty());
        assertEquals("1,hard,19/10/2026;12:01:00,Mor,Noy,Safa,Muhammed,01:05:04", example.toCsvRow());
    }

    @Test
    void readsLegacyAndCourseRecordsWithoutRewritingExistingHistory(@TempDir Path folder) throws IOException {
        SysData data = new SysData(folder);
        String old = "gameID,difficulty,timestamp,1st_place_name,2nd_place_name,3rd_place_name,4th_place_name,game_duration"
                + "\n" + TWO_PLAYER_ROW + "\n";
        Files.writeString(data.historyFile(), old);
        Game game = newGame(Difficulty.HARD, "A", "B");
        finish(game, 0);
        data.appendGameRecord(GameRecord.fromGame(game));
        assertTrue(Files.readString(data.historyFile()).startsWith(old));
        assertEquals(2, data.loadHistory().size());
        assertEquals(0, data.getSkippedHistoryRows());
    }

    @Test
    void roundTripsExistingTeamExampleRows() {
        assertRoundTrip(TWO_PLAYER_ROW);
        assertRoundTrip("G2,HARD,2026-12-11 11:30:00,Maya,Dan,Noa,Itay,00:31:05");
    }

    @Test
    void escapesUnicodeNamesWithCommasAndQuotesAndRoundTrips() {
        Game game = newGame(Difficulty.EASY, "Лия, Коэн", "ד\"ר");
        finish(game, 0);

        String row = GameRecord.fromGame(game).toCsvRow();

        assertTrue(row.endsWith(",\"Лия, Коэн\",\"ד\"\"ר\",,,00:00:00"));
        assertRoundTrip(row);
    }

    @Test
    void roundTripsZeroAndLargeDurations() {
        assertRoundTrip(PREFIX + "Noa,Itay,,,00:00:00");
        assertRoundTrip(PREFIX + "Noa,Itay,,,100:59:59");
        assertRoundTrip(PREFIX + "Noa,Itay,,,2562047788015215:30:07");
    }

    @Test
    void rejectsIncorrectColumnCountsAndHeader() {
        assertInvalid(PREFIX + "Noa,Itay,,00:12:41");
        assertInvalid(TWO_PLAYER_ROW + ",extra");
        assertInvalid(SysData.HISTORY_HEADER);
    }

    @Test
    void rejectsUnclosedQuotesBareQuotesAndTextAfterClosingQuote() {
        assertInvalid(PREFIX + "\"Noa,Itay,,,00:12:41");
        assertInvalid(PREFIX + "No\"a,Itay,,,00:12:41");
        assertInvalid(PREFIX + "\"Noa\"x,Itay,,,00:12:41");
    }

    @Test
    void rejectsMissingDuplicateAndNoncontiguousRanks() {
        assertInvalid(PREFIX + "Noa,,,,00:12:41");
        assertInvalid(PREFIX + "Noa, ,,,00:12:41");
        assertInvalid(PREFIX + "Noa,noa,,,00:12:41");
        assertInvalid(PREFIX + "Noa,,Itay,,00:12:41");
    }

    @Test
    void rejectsBlankIdUnknownDifficultyAndInvalidTimestamp() {
        assertInvalid(TWO_PLAYER_ROW.replace("G1,", " ,"));
        assertInvalid(TWO_PLAYER_ROW.replace("EASY", "UNKNOWN"));
        assertInvalid(TWO_PLAYER_ROW.replace("2026-12-11", "2026-02-29"));
        assertInvalid(TWO_PLAYER_ROW.replace("10:00:00", "24:00:00"));
    }

    @Test
    void rejectsInvalidAndOverflowingDurations() {
        assertInvalid(PREFIX + "Noa,Itay,,,1:02:03");
        assertInvalid(PREFIX + "Noa,Itay,,,-01:00:00");
        assertInvalid(PREFIX + "Noa,Itay,,,00:60:00");
        assertInvalid(PREFIX + "Noa,Itay,,,00:00:60");
        assertInvalid(PREFIX + "Noa,Itay,,,2562047788015215:30:08");
    }

    @Test
    void rejectsMissingRowsAndLineBreaksEvenInsideQuotes() {
        assertInvalid(null);
        assertInvalid("");
        assertInvalid(PREFIX + "\"Noa\rItay\",Dan,,,00:12:41");
        assertInvalid(TWO_PLAYER_ROW + "\n" + TWO_PLAYER_ROW);
    }

    @Test
    void appendsRealRecordsThroughSysDataWithoutLosingRows(@TempDir Path folder) throws IOException {
        SysData data = new SysData(folder);
        Game game = newGame(Difficulty.EASY, "Лия, Коэн", "ד\"ר");
        finish(game, 1);
        GameRecord completed = GameRecord.fromGame(game);

        data.appendGameRecord(GameRecord.fromCsvRow(TWO_PLAYER_ROW));
        data.appendGameRecord(completed);

        List<String> lines = Files.readAllLines(data.historyFile(), StandardCharsets.UTF_8);
        assertEquals(List.of(SysData.HISTORY_HEADER, TWO_PLAYER_ROW, completed.toCsvRow()), lines);
        assertRoundTrip(lines.get(2));
    }

    private static Game newGame(Difficulty difficulty, String... names) {
        DifficultyConfig config = DifficultyConfig.forDifficulty(difficulty);
        PlayerColor[] colors = PlayerColor.values();
        List<Player> players = new ArrayList<>();
        for (int index = 0; index < names.length; index++) {
            players.add(new Player(names[index], colors[index]));
        }
        return new Game(config, new BoardFactory(new Random(42)).createBoard(config), players);
    }

    private static void finish(Game game, int... playerIndices) {
        for (int index : playerIndices) {
            game.completePlayer(game.getPlayers().get(index));
        }
    }

    private static void assertRoundTrip(String row) {
        assertEquals(row, GameRecord.fromCsvRow(row).toCsvRow());
    }

    private static void assertInvalid(String row) {
        assertThrows(IllegalArgumentException.class, () -> GameRecord.fromCsvRow(row), String.valueOf(row));
    }
}
