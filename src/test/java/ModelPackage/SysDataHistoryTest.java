package ModelPackage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for saving game history in {@code history.csv} through SysData
 * (SRS FR-SI-02, FR-HIS-01, FR-HIS-02, FR-HIS-04, NFR-REL-03, DC-06).
 *
 * <p>Test design (Lecture 7, Practice 5):</p>
 * <ul>
 *   <li>Each test has an ID (TC-HIS-nn) in its display name, follows setup &ndash; call &ndash;
 *       assertion, and checks one behaviour. Tests do not depend on each other or on their order.</li>
 *   <li>Fixture: every test gets a new empty temporary data folder ({@code @TempDir}) and a new
 *       SysData on it ({@code @BeforeEach}), so the user's {@code ~/.cobra-ludo} is never touched.</li>
 *   <li>Normal inputs (first save, further saves, many saves) and abnormal inputs (null, blank,
 *       a row with a line break, an unreadable file) are both tested; every error message of
 *       {@code appendHistoryRow} is forced at least once.</li>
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
        assertEquals(List.of("gameID", "difficulty", "timestamp", "1st_place_name", "2nd_place_name",
                        "3rd_place_name", "4th_place_name", "game_duration"),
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

        assertTrue(error.getMessage().startsWith("The game could not be saved to history"),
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
}
