package ModelPackage;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * All per-difficulty parameters (Table 2 of the SRS).
 *
 * <p>Owner: Alina &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class DifficultyConfig {
    /** Easy: one shared track of 52 squares. */
    private static final List<Integer> EASY_TRACK_LENGTHS = List.of(52);
    /** Easy: 6 home-path squares per colour. */
    private static final int EASY_HOME_PATH_LENGTH = 6;
    /** Easy: 4 safe squares, placed at random each game. */
    private static final int EASY_SAFE_SQUARE_COUNT = 4;
    /** Easy: 4 arrow squares, one per colour. */
    private static final int EASY_ARROW_SQUARE_COUNT = 4;
    /** Easy: no surprise squares. */
    private static final int EASY_SURPRISE_SQUARE_COUNT = 0;
    /** Easy: only the regular steps die. */
    private static final List<DiceType> EASY_DICE_TYPES = List.of(DiceType.STEPS);

    private Difficulty difficulty;
    private List<Integer> trackLengths;
    private int homePathLength;
    private int safeSquareCount;
    private int arrowSquareCount;
    private Map<Difficulty, Integer> questionCounts;
    private int surpriseSquareCount;
    private List<DiceType> diceTypes;

    private DifficultyConfig(Difficulty difficulty, List<Integer> trackLengths, int homePathLength,
                             int safeSquareCount, int arrowSquareCount,
                             Map<Difficulty, Integer> questionCounts, int surpriseSquareCount,
                             List<DiceType> diceTypes) {
        this.difficulty = difficulty;
        this.trackLengths = List.copyOf(trackLengths);
        this.homePathLength = homePathLength;
        this.safeSquareCount = safeSquareCount;
        this.arrowSquareCount = arrowSquareCount;
        this.questionCounts = Collections.unmodifiableMap(new EnumMap<>(questionCounts));
        this.surpriseSquareCount = surpriseSquareCount;
        this.diceTypes = List.copyOf(diceTypes);
    }

    /**
     * Returns the parameters of a difficulty level.
     * Iteration 1 supports EASY only; MEDIUM and HARD are added in Iteration 2.
     *
     * @param level difficulty level
     * @return the configuration for that level
     * @throws UnsupportedOperationException for levels not supported yet
     */
    public static DifficultyConfig forDifficulty(Difficulty level) {
        if (level == Difficulty.EASY) {
            Map<Difficulty, Integer> noQuestions = new EnumMap<>(Difficulty.class);
            for (Difficulty questionLevel : Difficulty.values()) {
                noQuestions.put(questionLevel, 0);
            }
            return new DifficultyConfig(Difficulty.EASY, EASY_TRACK_LENGTHS, EASY_HOME_PATH_LENGTH,
                    EASY_SAFE_SQUARE_COUNT, EASY_ARROW_SQUARE_COUNT, noQuestions,
                    EASY_SURPRISE_SQUARE_COUNT, EASY_DICE_TYPES);
        }
        throw new UnsupportedOperationException("Difficulty " + level + " is planned for Iteration 2");
    }

    /**
     * @return the difficulty level of this configuration
     */
    public Difficulty getDifficulty() {
        return difficulty;
    }

    /**
     * @return number of home-path squares per colour
     */
    public int getHomePathLength() {
        return homePathLength;
    }

    /**
     * @return number of safe squares on the board
     */
    public int getSafeSquareCount() {
        return safeSquareCount;
    }

    /**
     * @return number of arrow squares on the board
     */
    public int getArrowSquareCount() {
        return arrowSquareCount;
    }

    /**
     * @return number of surprise squares on the board
     */
    public int getSurpriseSquareCount() {
        return surpriseSquareCount;
    }

    /**
     * @return number of shared tracks on the board
     */
    public int getTrackCount() {
        return trackLengths.size();
    }

    /**
     * @return total number of shared-track squares over all tracks
     */
    public int getTotalTrackLength() {
        int total = 0;
        for (int length : trackLengths) {
            total += length;
        }
        return total;
    }

    /**
     * @param level question difficulty
     * @return number of question squares of that difficulty on the board (0 if none)
     */
    public int getQuestionCount(Difficulty level) {
        return questionCounts.getOrDefault(level, 0);
    }

    public boolean usesDie(DiceType type) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
