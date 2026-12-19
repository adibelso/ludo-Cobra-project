package ModelPackage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Loading and saving the encrypted question bank (SRS DC-05, FR-SI-03, OR-02, NFR-SEC-01, NFR-REL-01).
 */
class SysDataQuestionsTest {

    @TempDir
    Path folder;

    private static Question question(int id, Difficulty level, String text, List<String> answers, int correct) {
        return new Question(id, text, level, answers, correct);
    }

    @Test
    void getInstanceAlwaysReturnsTheSameObject() {
        assertSame(SysData.getInstance(), SysData.getInstance());
    }

    @Test
    void encryptionRoundTrip() throws Exception {
        byte[] plain = "id,level\n1,EASY\n".getBytes(StandardCharsets.UTF_8);
        byte[] encrypted = SysData.encrypt(plain);
        assertFalse(new String(encrypted, StandardCharsets.ISO_8859_1).contains("EASY"), "stored as plain text");
        assertArrayEquals(plain, SysData.decrypt(encrypted));
    }

    @Test
    void csvKeepsCommasQuotesAndLineBreaks() {
        Question tricky = question(7, Difficulty.HARD, "Say \"hi\", then\nwait?",
                List.of("a, b", "\"c\"", "d", "e"), 2);
        List<Question> parsed = SysData.parseCsv(SysData.toCsv(List.of(tricky)));

        assertEquals(1, parsed.size());
        Question result = parsed.get(0);
        assertEquals(7, result.getId());
        assertEquals(Difficulty.HARD, result.getLevel());
        assertEquals(tricky.getText(), result.getText());
        assertEquals(tricky.getAnswers(), result.getAnswers());
        assertEquals("d", result.getCorrectAnswer());
    }

    @Test
    void csvLevelIgnoresCaseAndCorrectAnswerCountsFromOne() {
        List<Question> parsed = SysData.parseCsv(SysData.CSV_HEADER + "\r\n3,Medium,Q?,A,B,C,D,4\r\n");
        assertEquals(Difficulty.MEDIUM, parsed.get(0).getLevel());
        assertEquals("D", parsed.get(0).getCorrectAnswer());
    }

    @Test
    void savedQuestionsLoadAgain() throws Exception {
        String temporaryPassword = java.util.UUID.randomUUID().toString();
        Files.writeString(folder.resolve("admin.dat"), AdminCredential.create(temporaryPassword).toFileText());
        SysData data = new SysData(folder);
        data.loadQuestions();
        int count = data.getQuestions().size();
        assertTrue(data.loginAdmin(temporaryPassword));
        data.saveQuestions();

        SysData again = new SysData(folder);
        assertEquals(count, again.loadQuestions().size());
    }

    @Test
    void firstRunCopiesTheDefaultBankIntoTheDataFolder() {
        SysData data = new SysData(folder.resolve("new"));
        assertFalse(data.loadQuestions().isEmpty());
        assertTrue(Files.exists(folder.resolve("new").resolve("questions.enc")));
    }

    @Test
    void defaultBankIsValidWithAtLeastTenQuestionsPerLevel() {
        SysData data = new SysData(folder);
        List<Question> bank = data.loadQuestions();
        assertTrue(data.validateQuestionBank().isEmpty(), () -> String.join("\n", data.validateQuestionBank()));
        assertTrue(bank.size() >= 30);
        for (Difficulty level : Difficulty.values()) {
            assertTrue(bank.stream().filter(q -> q.getLevel() == level).count() >= 10, level + " has fewer than 10");
        }
    }

    // OR-02: use topic terms in the prompts as a smoke test, independent of IDs and row order.
    @ParameterizedTest(name = "Default bank covers {0}")
    @CsvSource({
            "Agile, agile|agility",
            "Scrum, scrum|sprint goal|product backlog",
            "MVC, mvc|model.view.controller",
            "Design patterns, design pattern|strategy pattern|observer pattern",
            "QA, quality assurance|equivalence partitioning|regression testing|white-box testing",
            "Software design, software design|layered architecture|hexagonal architecture|microservices"
    })
    void defaultBankCoversRequiredTopic(String topic, String terms) {
        List<Question> bank = new SysData(folder).loadQuestions();
        Pattern pattern = Pattern.compile("\\b(" + terms + ")\\b", Pattern.CASE_INSENSITIVE);
        assertTrue(bank.stream().anyMatch(q -> pattern.matcher(q.getText()).find()),
                "Missing topic in default question bank: " + topic);
    }

    @Test
    void existingEncryptedBankSurvivesStartupUnchanged() throws Exception {
        Path file = folder.resolve("questions.enc");
        List<Question> custom = List.of(question(1001, Difficulty.MEDIUM, "Custom question?",
                List.of("A", "B", "C", "D"), 2));
        byte[] original = SysData.encrypt(SysData.toCsv(custom).getBytes(StandardCharsets.UTF_8));
        Files.write(file, original);

        List<Question> loaded = new SysData(folder).loadQuestions();

        assertEquals(SysData.toCsv(custom), SysData.toCsv(loaded));
        assertArrayEquals(original, Files.readAllBytes(file));
    }

    @Test
    void damagedFileIsReportedAndTheOldQuestionsAreKept() throws Exception {
        SysData data = new SysData(folder);
        int count = data.loadQuestions().size();
        Path file = folder.resolve("questions.enc");
        byte[] bytes = Files.readAllBytes(file);
        bytes[bytes.length - 1] ^= 1;
        Files.write(file, bytes);

        IllegalStateException error = assertThrows(IllegalStateException.class, data::loadQuestions);
        assertTrue(error.getMessage().contains("damaged"));
        assertFalse(error.getMessage().contains(folder.toString()));
        assertEquals(count, data.getQuestions().size());
    }

    @Test
    void plainTextFileIsRejected() throws Exception {
        Files.writeString(folder.resolve("questions.enc"), SysData.CSV_HEADER + "\n1,EASY,Q?,A,B,C,D,1\n");
        assertThrows(IllegalStateException.class, () -> new SysData(folder).loadQuestions());
    }

    @Test
    void malformedRowIsReported() {
        assertThrows(IllegalStateException.class, () -> SysData.parseCsv(SysData.CSV_HEADER + "\n1,EASY,Q?,A,B\n"));
        assertThrows(IllegalStateException.class, () -> SysData.parseCsv(SysData.CSV_HEADER + "\nx,EASY,Q?,A,B,C,D,1\n"));
        assertThrows(IllegalStateException.class, () -> SysData.parseCsv(SysData.CSV_HEADER + "\n1,EXPERT,Q?,A,B,C,D,1\n"));
        assertThrows(IllegalStateException.class, () -> SysData.parseCsv("no header\n"));
    }

    @Test
    void duplicateIdsAndInvalidQuestionsAreReported() throws Exception {
        String csv = SysData.CSV_HEADER + "\n"
                + "1,EASY,Q1?,A,B,C,D,1\n"
                + "1,EASY,Q2?,A,B,C,D,1\n"
                + "2,HARD,Q3?,A,A,C,D,5\n";
        Files.write(folder.resolve("questions.enc"), SysData.encrypt(csv.getBytes(StandardCharsets.UTF_8)));
        SysData data = new SysData(folder);
        data.loadQuestions();

        List<String> errors = data.validateQuestionBank();
        assertTrue(errors.stream().anyMatch(e -> e.startsWith("Question 1:") && e.contains("ID")));
        assertTrue(errors.stream().anyMatch(e -> e.startsWith("Question 2:") && e.contains("repeats")));
        assertTrue(errors.stream().anyMatch(e -> e.startsWith("Question 2:") && e.contains("correct answer")));
    }
}
