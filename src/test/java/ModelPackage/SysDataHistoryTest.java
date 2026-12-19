package ModelPackage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for saving and reading game history in {@code history.csv} through SysData
 * (SRS FR-SI-02, FR-HIS-01&ndash;04, NFR-REL-01&ndash;03, NFR-PERF-04, DC-06).
 *
 * <p>Test design (Lecture 7, Practice 5):</p>
 * <ul>
 *   <li>Each test has an ID (TC-HIS-nn) in its display name, follows setup &ndash; call &ndash;
 *       assertion, and checks one behaviour. Tests do not depend on each other or on their order.</li>
 *   <li>Fixture: every test gets a new empty temporary data folder ({@code @TempDir}) and a new
 *       SysData on it ({@code @BeforeEach}), so the user's {@code ~/.cobra-ludo} is never touched.</li>
 *   <li>Normal inputs (first save, further saves, many saves) and abnormal inputs (null, blank,
 *       a row with a line break, an unreadable file) are both tested; every error message of
 *       {@code appendHistoryRow} and {@code loadHistory} is forced at least once.</li>
 *   <li>Stub (Practice 5): reading is tested through {@code loadHistory(parser)} with
 *       {@link StubParser} in place of {@code GameRecord.fromCsvRow}, so these tests do not depend
 *       on the real GameRecord.</li>
 *   <li>Loop testing (Lecture 6): the loop over the rows of the file is run 0 times (no file,
 *       header only), once, twice, a typical number of times (5) and many times (1,000).</li>
 * </ul>
 *
 * <p>Owner: Daria Glikman &middot; created 11.12.2026 &middot; iteration 3.</p>
 */
class SysDataHistoryTest {

    private static final String ROW_1 = "G1,EASY,2026-12-11 10:00:00,Noa,Itay,,,00:12:41";
    private static final String ROW_2 = "G2,HARD,2026-12-11 11:30:00,Maya,Dan,Noa,Itay,00:31:05";

    @TempDir
    Path folder;

    /** The SysData under test, on the empty temporary folder of this test. */
    private SysData data;

    @BeforeEach
    void setUp() {
        data = new SysData(folder);
    }

    private List<String> savedLines() throws IOException {
        return Files.readAllLines(data.historyFile(), StandardCharsets.UTF_8);
    }

    private List<Path> filesInFolder() throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.toList();
        }
    }

    // ----- normal operation -----

    @Test
    @DisplayName("TC-HIS-01: the header has the 8 columns of the course template, in order")
    void headerFollowsTheCourseTemplate() {
        assertEquals(List.of("gameID", "difficulty", "timestamp(DD/MM/YYYY; HH:MM:SS)",
                        "1st_place_name", "2nd_place_name", "3rd_place_name", "4rd_place_name",
                        "game_duration(HH:MM:SS)"),
                List.of(SysData.HISTORY_HEADER.split(",")),
                "history.csv must use the template columns (DC-06)");
    }

    @Test
    @DisplayName("TC-HIS-02: the first saved game creates history.csv with the header (FR-HIS-04)")
    void firstSaveCreatesTheFileWithTheHeader() throws IOException {
        assertFalse(Files.exists(data.historyFile()), "precondition: no history file yet");

        data.appendHistoryRow(ROW_1);

        assertEquals(List.of(SysData.HISTORY_HEADER, ROW_1), savedLines(),
                "the new file must hold the header and the first record");
    }

    @Test
    @DisplayName("TC-HIS-03: a missing data folder is created on the first save (FR-HIS-04)")
    void missingDataFolderIsCreated() throws IOException {
        data = new SysData(folder.resolve("new").resolve("cobra"));

        data.appendHistoryRow(ROW_1);

        assertEquals(List.of(SysData.HISTORY_HEADER, ROW_1), savedLines());
    }

    @Test
    @DisplayName("TC-HIS-04: a new record keeps the existing ones, in order (FR-HIS-02)")
    void newRecordKeepsTheExistingHistory() throws IOException {
        data.appendHistoryRow(ROW_1);

        data.appendHistoryRow(ROW_2);

        assertEquals(List.of(SysData.HISTORY_HEADER, ROW_1, ROW_2), savedLines());
    }

    @Test
    @DisplayName("TC-HIS-05: the header is written once, also when a new run saves (FR-HIS-02)")
    void headerIsWrittenOnlyOnceAcrossRuns() throws IOException {
        data.appendHistoryRow(ROW_1);
        data = new SysData(folder);                   // the next run of the application

        data.appendHistoryRow(ROW_2);

        assertEquals(List.of(SysData.HISTORY_HEADER, ROW_1, ROW_2), savedLines());
    }

    @Test
    @DisplayName("TC-HIS-06: 100 saves in a row keep all 100 records (repeated input)")
    void manySavesKeepEveryRecord() throws IOException {
        List<String> expected = new ArrayList<>(List.of(SysData.HISTORY_HEADER));
        for (int game = 1; game <= 100; game++) {
            String row = "G" + game + ",MEDIUM,2026-12-11 12:00:00,Noa,Itay,,,00:10:00";
            data.appendHistoryRow(row);
            expected.add(row);
        }

        assertEquals(expected, savedLines(), "no record may be lost or reordered");
    }

    @Test
    @DisplayName("TC-HIS-07: a file without a final line break gets the record on a new line")
    void fileWithoutFinalLineBreakGetsTheRecordOnANewLine() throws IOException {
        Files.writeString(data.historyFile(), SysData.HISTORY_HEADER + "\n" + ROW_1, StandardCharsets.UTF_8);

        data.appendHistoryRow(ROW_2);

        assertEquals(List.of(SysData.HISTORY_HEADER, ROW_1, ROW_2), savedLines());
    }

    @Test
    @DisplayName("TC-HIS-08: an existing empty history file gets the header first (zero-length input)")
    void emptyExistingFileGetsTheHeaderFirst() throws IOException {
        Files.writeString(data.historyFile(), "", StandardCharsets.UTF_8);

        data.appendHistoryRow(ROW_1);

        assertEquals(List.of(SysData.HISTORY_HEADER, ROW_1), savedLines(),
                "an empty file must get the header, like a missing one (FR-HIS-04)");
    }

    @Test
    @DisplayName("TC-HIS-09: names in any language are saved unchanged in UTF-8 (FR-SI-02)")
    void namesInAnyLanguageAreKept() throws IOException {
        String row = "G3,MEDIUM,2026-12-11 12:00:00,דריה,Алина,,,00:05:00";

        data.appendHistoryRow(row);

        assertEquals(row, savedLines().get(1));
    }

    @Test
    @DisplayName("TC-HIS-10: a successful save leaves no temporary file (NFR-REL-03)")
    void saveLeavesNoTemporaryFile() throws IOException {
        data.appendHistoryRow(ROW_1);
        data.appendHistoryRow(ROW_2);

        assertEquals(List.of(data.historyFile()), filesInFolder());
    }

    // ----- abnormal inputs and failures -----

    @Test
    @DisplayName("TC-HIS-11: a failed save reports an error and changes nothing (NFR-REL-03)")
    void failedSaveReportsAnErrorAndChangesNothing() throws IOException {
        // history.csv is a folder here, so it cannot be read or replaced.
        Files.createDirectories(data.historyFile());
        Files.writeString(data.historyFile().resolve("keep.txt"), "old", StandardCharsets.UTF_8);

        IllegalStateException error =
                assertThrows(IllegalStateException.class, () -> data.appendHistoryRow(ROW_1));

        assertEquals("The game could not be saved to history. Check the file and its permissions.",
                error.getMessage(),
                "the user needs a clear message, got: " + error.getMessage());
        assertEquals("old", Files.readString(data.historyFile().resolve("keep.txt")),
                "existing data must not change");
        assertEquals(List.of(data.historyFile()), filesInFolder(), "no temporary file may be left");
    }

    @Test
    @DisplayName("TC-HIS-12: a row with a line break is rejected and nothing is written")
    void rowWithALineBreakIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> data.appendHistoryRow(ROW_1 + "\n" + ROW_2));
        assertThrows(IllegalArgumentException.class, () -> data.appendHistoryRow(ROW_1 + "\r"));
        assertFalse(Files.exists(data.historyFile()));
    }

    @Test
    @DisplayName("TC-HIS-13: a blank row is rejected and nothing is written")
    void blankRowIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> data.appendHistoryRow(""));
        assertThrows(IllegalArgumentException.class, () -> data.appendHistoryRow("   "));
        assertFalse(Files.exists(data.historyFile()));
    }

    @Test
    @DisplayName("TC-HIS-14: a null row is rejected and nothing is written")
    void nullRowIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> data.appendHistoryRow(null));
        assertFalse(Files.exists(data.historyFile()));
    }

    @Test
    @DisplayName("TC-HIS-15: a null game record is rejected and nothing is written")
    void nullRecordIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> data.appendGameRecord(null));
        assertFalse(Files.exists(data.historyFile()));
    }

    // ----- reading the history: loadHistory (NFR-REL-02, FR-HIS-03) -----

    /**
     * Stub for {@code GameRecord.fromCsvRow}: returns a new record for every row, remembers which
     * record belongs to which row, and rejects a row that starts with "BAD" or returns null for a
     * row that starts with "NULL", as a real parser does for a malformed row.
     */
    private static final class StubParser implements Function<String, GameRecord> {
        final Map<String, GameRecord> recordOfRow = new LinkedHashMap<>();

        @Override
        public GameRecord apply(String row) {
            if (row.startsWith("BAD")) {
                throw new IllegalArgumentException("malformed row");
            }
            if (row.startsWith("NULL")) {
                return null;
            }
            GameRecord record = new GameRecord();
            recordOfRow.put(row, record);
            return record;
        }

        /** The records of the given rows, in the given order. */
        List<GameRecord> recordsOf(String... rows) {
            List<GameRecord> records = new ArrayList<>();
            for (String row : rows) {
                records.add(recordOfRow.get(row));
            }
            return records;
        }
    }

    private final StubParser stub = new StubParser();

    private void writeHistory(String... lines) throws IOException {
        Files.writeString(data.historyFile(), String.join("\n", lines) + "\n", StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("TC-HIS-16: no history file means no games (loop runs 0 times)")
    void missingFileGivesAnEmptyHistory() {
        assertEquals(List.of(), data.loadHistory(stub));
        assertEquals(0, data.getSkippedHistoryRows());
        assertFalse(Files.exists(data.historyFile()), "reading must not create the file");
    }

    @Test
    @DisplayName("TC-HIS-17: a file with only the header gives no games (loop body skips the header)")
    void headerOnlyGivesAnEmptyHistory() throws IOException {
        writeHistory(SysData.HISTORY_HEADER);

        assertEquals(List.of(), data.loadHistory(stub));
        assertEquals(List.of(), List.copyOf(stub.recordOfRow.keySet()), "the header is never parsed");
    }

    @Test
    @DisplayName("TC-HIS-18: one saved game is read (loop runs once)")
    void oneGameIsRead() throws IOException {
        writeHistory(SysData.HISTORY_HEADER, ROW_1);

        List<GameRecord> history = data.loadHistory(stub);


        assertEquals(stub.recordsOf(ROW_1), history);
    }

    @Test
    @DisplayName("TC-HIS-19: two saved games are read in file order (loop runs twice)")
    void twoGamesAreReadInOrder() throws IOException {
        writeHistory(SysData.HISTORY_HEADER, ROW_1, ROW_2);

        List<GameRecord> history = data.loadHistory(stub);

        assertEquals(stub.recordsOf(ROW_1, ROW_2), history);
        assertSame(stub.recordOfRow.get(ROW_1), history.get(0), "the oldest game comes first");
    }

    @Test
    @DisplayName("TC-HIS-20: rows written by appendHistoryRow are read back in the same order (5 games)")
    void savedGamesAreReadBack() {
        String[] rows = new String[5];
        for (int game = 0; game < rows.length; game++) {
            rows[game] = "G" + game + ",EASY,2026-12-11 12:00:00,Noa,Itay,,,00:10:0" + game;
            data.appendHistoryRow(rows[game]);
        }

        List<GameRecord> history = data.loadHistory(stub);


        assertEquals(stub.recordsOf(rows), history);
    }

    @Test
    @DisplayName("TC-HIS-21: 1,000 games are read within 5 seconds (NFR-PERF-04, loop runs many times)")
    void thousandGamesAreReadQuickly() throws IOException {
        List<String> lines = new ArrayList<>(List.of(SysData.HISTORY_HEADER));
        for (int game = 1; game <= 1000; game++) {
            lines.add("G" + game + ",HARD,2026-12-11 12:00:00,Noa,Itay,Maya,Dan,00:30:00");
        }
        writeHistory(lines.toArray(String[]::new));

        List<GameRecord> history = assertTimeoutPreemptively(Duration.ofSeconds(5),
                () -> data.loadHistory(stub));

        assertEquals(1000, history.size());
    }

    @Test
    @DisplayName("TC-HIS-22: malformed rows at the start, middle and end are skipped; valid ones remain (NFR-REL-02)")
    void malformedRowsAreSkipped() throws IOException {
        writeHistory(SysData.HISTORY_HEADER, "BAD first", ROW_1, "BAD middle", ROW_2, "BAD last");

        List<GameRecord> history = data.loadHistory(stub);


        assertEquals(stub.recordsOf(ROW_1, ROW_2), history);
        assertEquals(3, data.getSkippedHistoryRows());
    }

    @Test
    @DisplayName("TC-HIS-23: a row the parser cannot turn into a record (null) is skipped")
    void rowParsedToNullIsSkipped() throws IOException {
        writeHistory(SysData.HISTORY_HEADER, "NULL row", ROW_1);

        List<GameRecord> history = data.loadHistory(stub);


        assertEquals(stub.recordsOf(ROW_1), history);
        assertEquals(1, data.getSkippedHistoryRows());
    }

    @Test
    @DisplayName("TC-HIS-24: blank lines are ignored and are not counted as skipped")
    void blankLinesAreIgnored() throws IOException {
        writeHistory(SysData.HISTORY_HEADER, "", ROW_1, "   ", ROW_2, "");

        List<GameRecord> history = data.loadHistory(stub);


        assertEquals(stub.recordsOf(ROW_1, ROW_2), history);
        assertEquals(0, data.getSkippedHistoryRows());
    }

    @Test
    @DisplayName("TC-HIS-25: a file without a header is read from its first row")
    void fileWithoutHeaderIsReadFromTheFirstRow() throws IOException {
        writeHistory(ROW_1, ROW_2);

        List<GameRecord> history = data.loadHistory(stub);


        assertEquals(stub.recordsOf(ROW_1, ROW_2), history);
    }

    @Test
    @DisplayName("TC-HIS-26: a header saved by a spreadsheet (byte order mark, spaces) is recognised")
    void headerWithByteOrderMarkIsRecognised() throws IOException {
        writeHistory("\uFEFF" + SysData.HISTORY_HEADER.replace(",", ", "), ROW_1);

        List<GameRecord> history = data.loadHistory(stub);


        assertEquals(stub.recordsOf(ROW_1), history);
        assertEquals(0, data.getSkippedHistoryRows());
    }

    @Test
    @DisplayName("TC-HIS-27: the skipped count belongs to the last load only")
    void skippedCountIsResetOnEveryLoad() throws IOException {
        writeHistory(SysData.HISTORY_HEADER, "BAD row", ROW_1);
        data.loadHistory(stub);
        writeHistory(SysData.HISTORY_HEADER, ROW_1);

        data.loadHistory(stub);

        assertEquals(0, data.getSkippedHistoryRows());
    }

    @Test
    @DisplayName("TC-HIS-28: an unreadable history file gives a clear message (NFR-REL-01)")
    void unreadableFileGivesAClearMessage() throws IOException {
        Files.createDirectories(data.historyFile());   // a folder cannot be read as a file

        IllegalStateException error =
                assertThrows(IllegalStateException.class, () -> data.loadHistory(stub));

        assertTrue(error.getMessage().startsWith("The game history could not be read"),
                "the user needs a clear message, got: " + error.getMessage());
    }

    @Test
    @DisplayName("TC-HIS-29: a null parser is rejected")
    void nullParserIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> data.loadHistory(null));
    }

    // ----- white-box test case of Exercise 6 -----

    /**
     * WB-DARIA-01 (iteration3_tests_COBRA): one input that takes every branch of the reading loop
     * of {@code loadHistory}. Path: header skipped, valid row added, blank line skipped, parser
     * exception counted, null result counted, loop ends. Branch coverage of the loop: 8 of 8.
     */
    @Test
    @DisplayName("TC-HIS-30: WB-DARIA-01 path: header, valid row, blank line, BAD row and NULL row in one file")
    void whiteBoxPathCoversEveryBranchOfTheLoop() throws IOException {
        writeHistory(SysData.HISTORY_HEADER, ROW_1, "", "BAD row", "NULL row");

        List<GameRecord> history = data.loadHistory(stub);

        assertEquals(stub.recordsOf(ROW_1), history, "only the valid row becomes a record");
        assertEquals(2, data.getSkippedHistoryRows(), "the BAD row and the NULL row are skipped");
    }

    // ----- defects found in Alina's integration review, 12.12 (NFR-REL-02) -----

    /** A row whose bytes are not valid UTF-8, e.g. after the file was edited in another program. */
    private static final byte[] BROKEN_UTF8_ROW =
            {'G', '9', ',', 'E', 'A', 'S', 'Y', ',', (byte) 0xC3, (byte) 0x28, ',', (byte) 0xFF};

    private void writeHistoryWithBrokenRow() throws IOException {
        byte[] start = (SysData.HISTORY_HEADER + "\n" + ROW_1 + "\n").getBytes(StandardCharsets.UTF_8);
        byte[] end = ("\n" + ROW_2 + "\n").getBytes(StandardCharsets.UTF_8);
        byte[] all = new byte[start.length + BROKEN_UTF8_ROW.length + end.length];
        System.arraycopy(start, 0, all, 0, start.length);
        System.arraycopy(BROKEN_UTF8_ROW, 0, all, start.length, BROKEN_UTF8_ROW.length);
        System.arraycopy(end, 0, all, start.length + BROKEN_UTF8_ROW.length, end.length);
        Files.write(data.historyFile(), all);
    }

    @Test
    @DisplayName("TC-HIS-31: a row that is not valid UTF-8 is skipped; the valid games are still read")
    void rowWithBrokenEncodingIsSkipped() throws IOException {
        writeHistoryWithBrokenRow();

        List<GameRecord> history = data.loadHistory(stub);

        assertEquals(stub.recordsOf(ROW_1, ROW_2), history, "one damaged row must not hide the others");
        assertEquals(1, data.getSkippedHistoryRows(), "the damaged row is counted as skipped");
    }

    @Test
    @DisplayName("TC-HIS-32: a new game is saved after a row that is not valid UTF-8; that row is kept as it was")
    void saveWorksAfterARowWithBrokenEncoding() throws IOException {
        writeHistoryWithBrokenRow();
        byte[] before = Files.readAllBytes(data.historyFile());

        data.appendHistoryRow(ROW_1);

        byte[] after = Files.readAllBytes(data.historyFile());
        byte[] added = (ROW_1 + "\n").getBytes(StandardCharsets.UTF_8);
        assertEquals(before.length + added.length, after.length, "only the new row is added");
        for (int i = 0; i < before.length; i++) {
            assertEquals(before[i], after[i], "byte " + i + " of the earlier history must not change");
        }
        assertEquals(3, data.loadHistory(stub).size(), "the 3 valid games are read back");
        assertEquals(1, data.getSkippedHistoryRows(), "the damaged row is still skipped, not lost");
    }

    @Test
    @DisplayName("TC-HIS-33: the skipped count is reset when the history file no longer exists")
    void skippedCountIsResetWhenTheFileIsGone() throws IOException {
        writeHistory(SysData.HISTORY_HEADER, "BAD row", ROW_1);
        data.loadHistory(stub);
        assertEquals(1, data.getSkippedHistoryRows(), "precondition: one row skipped");
        Files.delete(data.historyFile());

        assertEquals(List.of(), data.loadHistory(stub));

        assertEquals(0, data.getSkippedHistoryRows(), "no file means no skipped rows");
    }

    @Test
    @DisplayName("TC-HIS-34: the skipped count is reset when the history file cannot be read")
    void skippedCountIsResetWhenTheFileCannotBeRead() throws IOException {
        writeHistory(SysData.HISTORY_HEADER, "BAD row", ROW_1);
        data.loadHistory(stub);
        Files.delete(data.historyFile());
        Files.createDirectories(data.historyFile());   // a folder cannot be read as a file

        assertThrows(IllegalStateException.class, () -> data.loadHistory(stub));

        assertEquals(0, data.getSkippedHistoryRows(), "an old count must not be shown with the error");
    }
}
