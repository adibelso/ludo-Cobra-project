package ModelPackage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Saving game history in {@code history.csv} through SysData (SRS FR-SI-02, FR-HIS-01, FR-HIS-02,
 * FR-HIS-04, NFR-REL-03, DC-06). Every test uses its own temporary data folder, never the user's
 * {@code ~/.cobra-ludo}.
 *
 * <p>Owner: Daria &middot; iteration 3.</p>
 */
class SysDataHistoryTest {

    private static final String ROW_1 = "G1,EASY,2026-12-11 10:00:00,Noa,Itay,,,00:12:41";
    private static final String ROW_2 = "G2,HARD,2026-12-11 11:30:00,Maya,Dan,Noa,Itay,00:31:05";

    @TempDir
    Path folder;

    private List<String> lines(SysData data) throws IOException {
        return Files.readAllLines(data.historyFile(), StandardCharsets.UTF_8);
    }

    @Test
    void headerFollowsTheCourseTemplate() {
        String[] columns = SysData.HISTORY_HEADER.split(",");
        assertEquals(8, columns.length);
        assertEquals("gameID", columns[0]);
        assertEquals("difficulty", columns[1]);
        assertEquals("timestamp", columns[2]);
        assertEquals("1st_place_name", columns[3]);
        assertEquals("4th_place_name", columns[6]);
        assertEquals("game_duration", columns[7]);
    }

    /** FR-HIS-04: the first saved game creates the file with the required header. */
    @Test
    void firstSaveCreatesTheFileWithTheHeader() throws IOException {
        SysData data = new SysData(folder);
        assertFalse(Files.exists(data.historyFile()));

        data.appendHistoryRow(ROW_1);

        assertEquals(List.of(SysData.HISTORY_HEADER, ROW_1), lines(data));
    }

    /** FR-HIS-04: a missing data folder is created too. */
    @Test
    void missingDataFolderIsCreated() throws IOException {
        SysData data = new SysData(folder.resolve("new").resolve("cobra"));

        data.appendHistoryRow(ROW_1);

        assertEquals(List.of(SysData.HISTORY_HEADER, ROW_1), lines(data));
    }

    /** FR-HIS-02: a new record is added after the existing ones; nothing is lost or reordered. */
    @Test
    void newRecordKeepsTheExistingHistory() throws IOException {
        SysData data = new SysData(folder);
        data.appendHistoryRow(ROW_1);

        data.appendHistoryRow(ROW_2);

        assertEquals(List.of(SysData.HISTORY_HEADER, ROW_1, ROW_2), lines(data));
    }

    /** The header is written once, also when the file is saved by a new SysData (a new run). */
    @Test
    void headerIsWrittenOnlyOnceAcrossRuns() throws IOException {
        new SysData(folder).appendHistoryRow(ROW_1);

        SysData nextRun = new SysData(folder);
        nextRun.appendHistoryRow(ROW_2);

        List<String> lines = lines(nextRun);
        assertEquals(3, lines.size());
        assertEquals(1, lines.stream().filter(SysData.HISTORY_HEADER::equals).count());
    }

    /** A file edited by hand without a final line break still gets the new record on its own line. */
    @Test
    void fileWithoutFinalLineBreakGetsTheRecordOnANewLine() throws IOException {
        SysData data = new SysData(folder);
        Files.writeString(data.historyFile(), SysData.HISTORY_HEADER + "\n" + ROW_1, StandardCharsets.UTF_8);

        data.appendHistoryRow(ROW_2);

        assertEquals(List.of(SysData.HISTORY_HEADER, ROW_1, ROW_2), lines(data));
    }

    /** FR-SI-02: the file is UTF-8, so names in any language are kept. */
    @Test
    void namesInAnyLanguageAreKept() throws IOException {
        SysData data = new SysData(folder);
        String row = "G3,MEDIUM,2026-12-11 12:00:00,דריה,Алина,,,00:05:00";

        data.appendHistoryRow(row);

        assertEquals(row, lines(data).get(1));
    }

    /** NFR-REL-03: a successful save leaves no temporary file behind. */
    @Test
    void saveLeavesNoTemporaryFile() throws IOException {
        SysData data = new SysData(folder);
        data.appendHistoryRow(ROW_1);
        data.appendHistoryRow(ROW_2);

        try (Stream<Path> files = Files.list(folder)) {
            assertEquals(List.of(data.historyFile()), files.toList());
        }
    }

    /**
     * NFR-REL-03: when the save fails, the user gets a message, no temporary file is left, and the
     * existing history entry is not changed. Here "history.csv" is a folder, so it cannot be read.
     */
    @Test
    void failedSaveReportsAnErrorAndChangesNothing() throws IOException {
        SysData data = new SysData(folder);
        Files.createDirectories(data.historyFile());
        Files.writeString(data.historyFile().resolve("keep.txt"), "old", StandardCharsets.UTF_8);

        IllegalStateException error =
                assertThrows(IllegalStateException.class, () -> data.appendHistoryRow(ROW_1));

        assertTrue(error.getMessage().startsWith("The game could not be saved to history"));
        assertEquals("old", Files.readString(data.historyFile().resolve("keep.txt")));
        try (Stream<Path> files = Files.list(folder)) {
            assertEquals(List.of(data.historyFile()), files.toList());
        }
    }

    /** A record must be exactly one line, so it can never break the CSV structure. */
    @Test
    void rowWithALineBreakIsRejected() {
        SysData data = new SysData(folder);

        assertThrows(IllegalArgumentException.class, () -> data.appendHistoryRow(ROW_1 + "\n" + ROW_2));
        assertFalse(Files.exists(data.historyFile()));
    }

    @Test
    void blankRowIsRejected() {
        SysData data = new SysData(folder);

        assertThrows(IllegalArgumentException.class, () -> data.appendHistoryRow("  "));
        assertThrows(IllegalArgumentException.class, () -> data.appendHistoryRow(null));
        assertFalse(Files.exists(data.historyFile()));
    }

    @Test
    void nullRecordIsRejected() {
        SysData data = new SysData(folder);

        assertThrows(IllegalArgumentException.class, () -> data.appendGameRecord(null));
        assertFalse(Files.exists(data.historyFile()));
    }
}
