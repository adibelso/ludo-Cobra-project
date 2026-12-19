package ModelPackage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** Exercise 6: question-management validation, persistence and game snapshots. */
class SysDataQuestionManagementTest {
    private static final String TEST_PASSWORD = "question-management-test";
    private static final String MISSING_HARD = "At least one question must remain at the HARD level.";
    private static final List<String> ANSWERS = List.of("First", "Second", "Third", "Fourth");

    @TempDir
    Path directory;

    private SysData data;
    private Path bankFile;

    @BeforeEach
    void loadTestBankAndLogIn() throws Exception {
        bankFile = directory.resolve("questions.enc");
        List<Question> bank = new ArrayList<>();
        for (int id = 1; id <= 29; id++) {
            bank.add(question(id, Difficulty.EASY));
        }
        bank.add(question(30, Difficulty.MEDIUM));
        bank.add(question(31, Difficulty.HARD));
        Files.write(bankFile, SysData.encrypt(SysData.toCsv(bank).getBytes(StandardCharsets.UTF_8)));
        Files.writeString(directory.resolve("admin.dat"),
                AdminCredential.create(TEST_PASSWORD).toFileText());
        data = new SysData(directory);
        data.loadQuestions();
        assertTrue(data.loginAdmin(TEST_PASSWORD));
    }

    @Test
    void managementSnapshotRequiresAnActiveSession() {
        assertEquals(31, data.getQuestionsForAdmin().size());
        data.logoutAdmin();
        data.initializeQuestionBank();
        assertThrows(IllegalStateException.class, data::getQuestionsForAdmin);
        assertTrue(data.loginAdmin(TEST_PASSWORD));
        assertEquals(31, data.getQuestionsForAdmin().size());
    }

    @Test
    void managementSnapshotRequiresASuccessfulLoad() {
        SysData fresh = new SysData(directory);
        assertTrue(fresh.loginAdmin(TEST_PASSWORD));
        assertThrows(IllegalStateException.class, fresh::getQuestionsForAdmin);
    }

    @Test
    void publicGameAccessDoesNotExposeTheBankOrPendingAnswerKey() throws Exception {
        assertThrows(NoSuchMethodException.class, () -> SysData.class.getMethod("getQuestions"));
        assertThrows(NoSuchMethodException.class, () -> SysData.class.getMethod("loadQuestions"));
        assertThrows(NoSuchMethodException.class, () -> Game.class.getMethod("getQuestionDeck"));
        assertThrows(NoSuchMethodException.class, () -> GameManager.class.getMethod("getPendingQuestion"));
        assertEquals(void.class, SysData.class.getMethod("initializeQuestionBank").getReturnType());
    }

    @Test
    void directSaveAfterLogoutPreservesBank() throws Exception {
        byte[] before = Files.readAllBytes(bankFile);
        data.logoutAdmin();
        assertThrows(IllegalStateException.class, data::saveQuestions);
        assertArrayEquals(before, Files.readAllBytes(bankFile));
    }

    @Test
    void directSaveBeforeLoadingPreservesBankEvenWhenAuthenticated() throws Exception {
        byte[] before = Files.readAllBytes(bankFile);
        SysData fresh = new SysData(directory);
        assertTrue(fresh.loginAdmin(TEST_PASSWORD));
        assertThrows(IllegalStateException.class, fresh::saveQuestions);
        assertArrayEquals(before, Files.readAllBytes(bankFile));
    }

    @Test
    void qm01AddPersistsInTheEncryptedBank() throws Exception {
        Question question = new Question(32, "Comma, \"quote\"\nand newline?", Difficulty.EASY, ANSWERS, 0);

        assertEquals(List.of(), data.addQuestion(question));

        byte[] stored = Files.readAllBytes(bankFile);
        assertFalse(new String(stored, StandardCharsets.UTF_8).contains(question.getText()));
        List<Question> reloaded = new SysData(directory).loadQuestions();
        assertEquals(32, reloaded.size());
        assertEquals(question.getText(), reloaded.get(31).getText());
    }

    @Test
    void qm02RejectsAllWritesAfterLogout() {
        data.logoutAdmin();
        List<String> expected = List.of("Log in as administrator to change the question bank.");

        assertEquals(expected, data.addQuestion(question(32, Difficulty.EASY)));
        assertEquals(expected, data.updateQuestion(question(1, Difficulty.EASY)));
        assertEquals(expected, data.deleteQuestion(1));
        assertEquals(31, data.getQuestions().size());
    }

    @Test
    void qm03RejectsDuplicateIdWithoutWriting() throws Exception {
        byte[] original = Files.readAllBytes(bankFile);

        assertEquals(List.of("This question ID is already in use."),
                data.addQuestion(question(1, Difficulty.EASY)));

        assertArrayEquals(original, Files.readAllBytes(bankFile));
        assertEquals(31, data.getQuestions().size());
    }

    @Test
    void qm04RejectsBlankQuestionText() {
        Question invalid = new Question(32, "  ", Difficulty.EASY, ANSWERS, 0);

        assertEquals(List.of("Question text is empty"), data.addQuestion(invalid));
    }

    @Test
    void qm05RejectsMissingAnswer() {
        Question invalid = new Question(32, "Text?", Difficulty.EASY, List.of("A", "B", "", "D"), 0);

        assertEquals(List.of("Answer 3 is empty"), data.addQuestion(invalid));
    }

    @Test
    void qm06RejectsDuplicateAnswersOnUpdate() {
        Question invalid = new Question(1, "Text?", Difficulty.EASY, List.of("A", "B", " a ", "D"), 0);

        assertEquals(List.of("Answer 3 repeats another answer"), data.updateQuestion(invalid));
    }

    @Test
    void qm07UpdatePersistsAndRetainsId() {
        Question replacement = new Question(1, "Updated text?", Difficulty.MEDIUM, ANSWERS, 2);

        assertEquals(List.of(), data.updateQuestion(replacement));

        Question reloaded = new SysData(directory).loadQuestions().get(0);
        assertEquals(1, reloaded.getId());
        assertEquals("Updated text?", reloaded.getText());
        assertEquals(Difficulty.MEDIUM, reloaded.getLevel());
        assertEquals("Third", reloaded.getCorrectAnswer());
    }

    @Test
    void qm08UpdateCannotEmptyADifficulty() {
        assertEquals(List.of(MISSING_HARD), data.updateQuestion(question(31, Difficulty.EASY)));
        assertEquals(Difficulty.HARD, data.getQuestions().get(30).getLevel());
    }

    @Test
    void qm09DeleteCanLeaveExactlyThirty() {
        assertEquals(List.of(), data.deleteQuestion(1));

        List<Question> reloaded = new SysData(directory).loadQuestions();
        assertEquals(30, reloaded.size());
        assertFalse(reloaded.stream().anyMatch(question -> question.getId() == 1));
    }

    @Test
    void qm10DeleteCannotLeaveTwentyNine() {
        data.deleteQuestion(1);

        assertEquals(List.of("At least 30 questions must remain."), data.deleteQuestion(2));
        assertEquals(30, new SysData(directory).loadQuestions().size());
    }

    @Test
    void qm11DeleteCannotEmptyADifficulty() {
        assertEquals(List.of(MISSING_HARD), data.deleteQuestion(31));
        assertEquals(31, new SysData(directory).loadQuestions().size());
    }

    @Test
    void qm12UpdateAndDeleteRejectUnknownId() {
        List<String> expected = List.of("This question could not be found.");

        assertEquals(expected, data.updateQuestion(question(100, Difficulty.EASY)));
        assertEquals(expected, data.deleteQuestion(100));
    }

    @Test
    void qm13WriteFailurePreservesMemoryAndCleansUp() throws Exception {
        List<Question> original = data.getQuestions();
        Files.delete(bankFile);
        Files.createDirectory(bankFile);
        Path marker = Files.writeString(bankFile.resolve("marker"), "keep");

        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> data.addQuestion(question(32, Difficulty.EASY)));

        assertTrue(failure.getMessage().contains("could not be saved"));
        assertSame(original, data.getQuestions());
        assertEquals("keep", Files.readString(marker));
        try (var files = Files.list(directory)) {
            assertFalse(files.anyMatch(file -> file.getFileName().toString().endsWith(".tmp")));
        }
    }

    @Test
    void qm14ExistingDeckKeepsItsQuestionAndNewDeckUsesTheUpdate() {
        QuestionDeck existing = new QuestionDeck(data.getQuestions(), new Random(0));
        Question replacement = new Question(31, "New hard question?", Difficulty.HARD, ANSWERS, 0);

        assertEquals(List.of(), data.updateQuestion(replacement));

        QuestionDeck next = new QuestionDeck(data.getQuestions(), new Random(0));
        assertEquals("Question 31?", existing.drawQuestion(Difficulty.HARD).getText());
        assertEquals("New hard question?", next.drawQuestion(Difficulty.HARD).getText());
    }

    @Test
    void qm15FailedLoadPreventsOverwritingDamagedBank() throws Exception {
        byte[] damaged = {1, 2, 3};
        Files.write(bankFile, damaged);
        assertThrows(IllegalStateException.class, data::loadQuestions);

        assertEquals(List.of("Load the question bank successfully before making changes."),
                data.addQuestion(question(32, Difficulty.EASY)));
        assertArrayEquals(damaged, Files.readAllBytes(bankFile));
    }

    private static Question question(int id, Difficulty level) {
        return new Question(id, "Question " + id + "?", level, ANSWERS, 0);
    }
}
