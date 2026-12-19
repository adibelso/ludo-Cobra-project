package ModelPackage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * A trivia question with four answers.
 * SRS: §3.4 (question fields), FR-QM-02 (validation rules).
 *
 * <p>Owner: Roni &middot; first needed in iteration 2.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class Question {
    /** Number of answers every question has (SRS §3.4). */
    public static final int ANSWER_COUNT = 4;

    private int id;
    private String text;
    private Difficulty level;
    private List<String> answers;
    private int correctAnswerIndex;

    /**
     * Creates a question. Invalid values are kept as given so that {@link #validate()} can report them.
     *
     * @param id                 unique question ID
     * @param text               question text
     * @param level              difficulty level of the question
     * @param answers            the four answers in their stored order
     * @param correctAnswerIndex index (0–3) of the correct answer in {@code answers}
     */
    public Question(int id, String text, Difficulty level, List<String> answers, int correctAnswerIndex) {
        this.id = id;
        this.text = text;
        this.level = level;
        this.answers = answers == null
                ? List.of()
                : Collections.unmodifiableList(new ArrayList<>(answers));
        this.correctAnswerIndex = correctAnswerIndex;
    }

    /** {@return unique question identifier} */
    public int getId() {
        return id;
    }

    /** {@return question prompt without the answer choices} */
    public String getText() {
        return text;
    }

    /** {@return difficulty of this question} */
    public Difficulty getLevel() {
        return level;
    }

    /** {@return the answers in their stored order (unmodifiable)} */
    public List<String> getAnswers() {
        return answers;
    }

    /** {@return index (0–3) of the correct answer in {@link #getAnswers()}} */
    public int getCorrectAnswerIndex() {
        return correctAnswerIndex;
    }

    /**
     * Checks an answer using the original option order.
     *
     * @param answerIndex index of the chosen answer in {@link #getAnswers()}
     * @return true if it is the correct answer
     */
    public boolean isCorrect(int answerIndex) {
        return answerIndex == correctAnswerIndex;
    }

    /** {@return the text of the correct answer (FR-UI-04: shown after the player answers)} */
    public String getCorrectAnswer() {
        return answers.get(correctAnswerIndex);
    }

    /**
     * FR-QM-02: checks this question on its own. ID uniqueness is checked over the whole bank
     * by {@link SysData#validateQuestionBank()}.
     *
     * @return the problems found; empty if the question is valid
     */
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        if (id <= 0) {
            errors.add("ID must be a positive number");
        }
        if (text == null || text.isBlank()) {
            errors.add("Question text is empty");
        }
        if (level == null) {
            errors.add("Level is missing");
        }
        if (answers.size() != ANSWER_COUNT) {
            errors.add("Exactly " + ANSWER_COUNT + " answers are required");
        } else {
            Set<String> distinct = new HashSet<>();
            for (int index = 0; index < answers.size(); index++) {
                String answer = answers.get(index);
                if (answer == null || answer.isBlank()) {
                    errors.add("Answer " + (index + 1) + " is empty");
                } else if (!distinct.add(answer.trim().toLowerCase(Locale.ROOT))) {
                    errors.add("Answer " + (index + 1) + " repeats another answer");
                }
            }
        }
        if (correctAnswerIndex < 0 || correctAnswerIndex >= ANSWER_COUNT) {
            errors.add("The correct answer must be one of answers 1–" + ANSWER_COUNT);
        }
        return errors;
    }

    /** {@return question ID, level and prompt without the answer key} */
    @Override
    public String toString() {
        return "Question " + id + " (" + level + "): " + text;
    }
}
