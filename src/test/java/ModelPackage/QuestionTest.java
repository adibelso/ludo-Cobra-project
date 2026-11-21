package ModelPackage;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Question rules (SRS §3.4, FR-QM-02).
 */
class QuestionTest {

    private static Question question(int id, String text, Difficulty level, List<String> answers, int correct) {
        return new Question(id, text, level, answers, correct);
    }

    private static Question valid() {
        return question(1, "Which MVC part holds the data?", Difficulty.EASY,
                List.of("Model", "View", "Controller", "Router"), 0);
    }

    @Test
    void validQuestionHasNoErrors() {
        assertTrue(valid().validate().isEmpty());
    }

    @Test
    void correctAnswerIsCheckedByIndex() {
        Question question = valid();
        assertTrue(question.isCorrect(0));
        assertFalse(question.isCorrect(1));
        assertEquals("Model", question.getCorrectAnswer());
    }

    @Test
    void answersCannotBeChangedFromOutside() {
        List<String> answers = new ArrayList<>(List.of("A", "B", "C", "D"));
        Question question = question(1, "Q?", Difficulty.EASY, answers, 0);
        answers.set(0, "changed");
        assertEquals("A", question.getAnswers().get(0));
        assertThrows(UnsupportedOperationException.class, () -> question.getAnswers().set(0, "x"));
    }

    @Test
    void missingIdTextAndLevelAreReported() {
        Question question = question(0, "  ", null, List.of("A", "B", "C", "D"), 0);
        assertEquals(3, question.validate().size());
    }

    @Test
    void exactlyFourAnswersAreRequired() {
        assertFalse(question(1, "Q?", Difficulty.EASY, List.of("A", "B", "C"), 0).validate().isEmpty());
        assertFalse(question(1, "Q?", Difficulty.EASY, null, 0).validate().isEmpty());
    }

    @Test
    void answersMustBeFilledAndDistinct() {
        assertFalse(question(1, "Q?", Difficulty.EASY, List.of("A", " ", "C", "D"), 0).validate().isEmpty());
        assertFalse(question(1, "Q?", Difficulty.EASY, List.of("Model", "B", " model ", "D"), 0).validate().isEmpty());
    }

    @Test
    void correctAnswerMustBeOneOfTheFour() {
        assertFalse(question(1, "Q?", Difficulty.EASY, List.of("A", "B", "C", "D"), 4).validate().isEmpty());
        assertFalse(question(1, "Q?", Difficulty.EASY, List.of("A", "B", "C", "D"), -1).validate().isEmpty());
    }
}
