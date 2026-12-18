package ModelPackage;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Question draw order (SRS FR-QST-05, FR-QST-06).
 */
class QuestionDeckTest {

    private static List<Question> bank(int easy, int medium) {
        List<Question> questions = new ArrayList<>();
        int id = 1;
        for (int i = 0; i < easy; i++, id++) {
            questions.add(new Question(id, "Easy " + id, Difficulty.EASY, List.of("A", "B", "C", "D"), 0));
        }
        for (int i = 0; i < medium; i++, id++) {
            questions.add(new Question(id, "Medium " + id, Difficulty.MEDIUM, List.of("A", "B", "C", "D"), 0));
        }
        return questions;
    }

    @Test
    void drawsOnlyQuestionsOfTheRequestedLevel() {
        QuestionDeck deck = new QuestionDeck(bank(3, 3), new Random(1));
        for (int i = 0; i < 10; i++) {
            assertEquals(Difficulty.MEDIUM, deck.drawQuestion(Difficulty.MEDIUM).getLevel());
        }
    }

    @Test
    void noRepeatsUntilTheLevelIsUsedUpThenReshuffles() {
        QuestionDeck deck = new QuestionDeck(bank(5, 0), new Random(7));
        Set<Integer> firstRound = new HashSet<>();
        for (int i = 0; i < 5; i++) {
            assertTrue(firstRound.add(deck.drawQuestion(Difficulty.EASY).getId()), "repeat before the level was used up");
        }
        Set<Integer> secondRound = new HashSet<>();
        for (int i = 0; i < 5; i++) {
            assertTrue(secondRound.add(deck.drawQuestion(Difficulty.EASY).getId()));
        }
        assertEquals(firstRound, secondRound);
    }

    @Test
    void orderIsRandom() {
        List<Integer> first = new ArrayList<>();
        List<Integer> second = new ArrayList<>();
        QuestionDeck a = new QuestionDeck(bank(10, 0), new Random(1));
        QuestionDeck b = new QuestionDeck(bank(10, 0), new Random(2));
        for (int i = 0; i < 10; i++) {
            first.add(a.drawQuestion(Difficulty.EASY).getId());
            second.add(b.drawQuestion(Difficulty.EASY).getId());
        }
        assertNotEquals(first, second);
    }

    @Test
    void invalidQuestionsAreExcludedFromEveryCycleWithoutEditingTheBank() {
        List<Question> questions = bank(1, 0);
        questions.add(new Question(2, "Duplicate answers", Difficulty.EASY, List.of("A", "a", "C", "D"), 0));
        QuestionDeck deck = new QuestionDeck(questions, new Random(1));

        for (int draw = 0; draw < 3; draw++) {
            assertEquals(1, deck.drawQuestion(Difficulty.EASY).getId());
        }
        assertEquals(2, questions.size());
    }

    @Test
    void emptyLevelHasNoQuestions() {
        QuestionDeck deck = new QuestionDeck(bank(2, 0), new Random(1));
        assertTrue(deck.hasQuestions(Difficulty.EASY));
        assertFalse(deck.hasQuestions(Difficulty.HARD));
        assertNull(deck.drawQuestion(Difficulty.HARD));
    }

    @Test
    void laterBankChangesDoNotAffectARunningDeck() {
        List<Question> questions = bank(1, 0);
        QuestionDeck deck = new QuestionDeck(questions, new Random(1));
        questions.clear();
        assertTrue(deck.hasQuestions(Difficulty.EASY));
        assertNotNull(deck.drawQuestion(Difficulty.EASY));
    }
}
