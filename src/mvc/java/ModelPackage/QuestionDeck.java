package ModelPackage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Per-game question queues; no repeats until a level is used up.
 * SRS: FR-QST-05 (random question of the square's level, no repeats until the level is used up,
 * then reshuffle), FR-QST-06 (a level may have no valid questions).
 *
 * <p>A deck takes a copy of the bank when the game starts, so bank changes made during a game
 * apply from the next game.</p>
 *
 * <p>Owner: Roni &middot; first needed in iteration 2.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class QuestionDeck {
    private Map<Difficulty, List<Question>> questionsByLevel;
    private Map<Difficulty, List<Integer>> remainingIndices;
    private final Random random;

    /**
     * Groups valid questions by difficulty and shuffles the initial draw cycles.
     *
     * @param questions the question bank at game start
     * @param random    random source for the draw order (allows deterministic tests)
     * @throws IllegalArgumentException if an argument is null
     */
    public QuestionDeck(List<Question> questions, Random random) {
        if (questions == null || random == null) {
            throw new IllegalArgumentException("Questions and random source are required");
        }
        this.random = random;
        questionsByLevel = new EnumMap<>(Difficulty.class);
        remainingIndices = new EnumMap<>(Difficulty.class);
        for (Difficulty level : Difficulty.values()) {
            questionsByLevel.put(level, new ArrayList<>());
            remainingIndices.put(level, new ArrayList<>());
        }
        for (Question question : questions) {
            if (question != null && question.validate().isEmpty()) {
                questionsByLevel.get(question.getLevel()).add(question);
            }
        }
        for (Difficulty level : Difficulty.values()) {
            reshuffle(level);
        }
    }

    /**
     * FR-QST-05: draws a random question of the given level. Once every question of the level
     * was drawn, the level is reshuffled.
     *
     * @param level question difficulty
     * @return the question, or null if the level has no questions (FR-QST-06)
     */
    public Question drawQuestion(Difficulty level) {
        if (!hasQuestions(level)) {
            return null;
        }
        List<Integer> remaining = remainingIndices.get(level);
        if (remaining.isEmpty()) {
            reshuffle(level);
        }
        return questionsByLevel.get(level).get(remaining.remove(remaining.size() - 1));
    }

    /**
     * Puts every question of the level back and shuffles them.
     *
     * @param level question difficulty
     */
    public void reshuffle(Difficulty level) {
        List<Integer> remaining = remainingIndices.get(level);
        remaining.clear();
        for (int index = 0; index < questionsByLevel.get(level).size(); index++) {
            remaining.add(index);
        }
        Collections.shuffle(remaining, random);
    }

    /**
     * Checks whether a difficulty has any valid questions in this game.
     *
     * @param level question difficulty
     * @return true if the bank had at least one question of the level when the game started
     */
    public boolean hasQuestions(Difficulty level) {
        return level != null && !questionsByLevel.get(level).isEmpty();
    }
}
