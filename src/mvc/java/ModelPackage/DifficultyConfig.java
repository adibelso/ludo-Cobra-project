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

    /**
     * Collects the board dimensions, square counts and dice for one level.
     *
     * @param difficulty selected game level
     * @param trackLengths ring lengths from innermost to outermost
     * @param homePathLength number of home cells per colour
     * @param safeSquareCount number of safe squares across all tracks
     * @param arrowSquareCount total fixed arrows across all rings
     * @param questionCounts square counts by question difficulty
     * @param surpriseSquareCount total surprise squares on shared tracks
     * @param diceTypes dice available at this level
     */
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
     * Returns the board parameters for the selected difficulty
     * according to Table 2 of the SRS.
     *
     * @param level difficulty level
     * @return the configuration for that level
     */
    public static DifficultyConfig forDifficulty(Difficulty level) {
        return switch (level) {
            case EASY -> new DifficultyConfig(
                    Difficulty.EASY,
                    EASY_TRACK_LENGTHS,
                    EASY_HOME_PATH_LENGTH,
                    EASY_SAFE_SQUARE_COUNT,
                    EASY_ARROW_SQUARE_COUNT,
                    createQuestionCounts(0),
                    EASY_SURPRISE_SQUARE_COUNT,
                    EASY_DICE_TYPES
            );

            case MEDIUM -> new DifficultyConfig(
                    Difficulty.MEDIUM,
                    List.of(52, 64),
                    6,
                    8,
                    8,
                    createQuestionCounts(2),
                    2,
                    List.of(DiceType.STEPS, DiceType.BOOST)
            );

            case HARD -> new DifficultyConfig(
                    Difficulty.HARD,
                    List.of(52, 64, 72),
                    6,
                    12,
                    12,
                    createQuestionCounts(3),
                    3,
                    List.of(DiceType.STEPS, DiceType.ULTRABOOST)
            );
        };
    }


    /**
     * Creates question-square counts for all question levels.
     *
     * @param count number of question squares per difficulty
     * @return question counts by difficulty
     */
    private static Map<Difficulty, Integer> createQuestionCounts(int count) {
        Map<Difficulty, Integer> counts = new EnumMap<>(Difficulty.class);

        for (Difficulty questionLevel : Difficulty.values()) {
            counts.put(questionLevel, count);
        }

        return counts;
    }


    /** {@return the difficulty level of this configuration} */
    public Difficulty getDifficulty() {
        return difficulty;
    }

    /** {@return number of home-path squares per colour} */
    public int getHomePathLength() {
        return homePathLength;
    }

    /** {@return number of safe squares on the board} */
    public int getSafeSquareCount() {
        return safeSquareCount;
    }

    /** {@return number of arrow squares on the board} */
    public int getArrowSquareCount() {
        return arrowSquareCount;
    }

    /** {@return number of surprise squares on the board} */
    public int getSurpriseSquareCount() {
        return surpriseSquareCount;
    }

    /**
     * Returns the immutable shared-track lengths from innermost to outermost.
     *
     * @return shared ring lengths in configuration order
     */
    public List<Integer> getTrackLengths() {
        return trackLengths;
    }

    /** {@return number of shared tracks on the board} */
    public int getTrackCount() {
        return trackLengths.size();
    }

    /** {@return total number of shared-track squares over all tracks} */
    public int getTotalTrackLength() {
        int total = 0;
        for (int length : trackLengths) {
            total += length;
        }
        return total;
    }

    /**
     * Looks up how many tiles should draw questions of a given level.
     *
     * @param level question difficulty
     * @return number of question squares of that difficulty on the board (0 if none)
     */
    public int getQuestionCount(Difficulty level) {
        return questionCounts.getOrDefault(level, 0);
    }
    
    /**
     * Checks whether the selected difficulty uses the given die.
     *
     * @param type dice type
     * @return true if the die is used by this difficulty
     */
    public boolean usesDie(DiceType type) {
        return diceTypes.contains(type);
    }

}
