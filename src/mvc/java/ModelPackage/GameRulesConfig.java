package ModelPackage;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/**
 * Game rule values: the constants of the turn rules, the question steps of Table 3 and the
 * surprise weights of Table 4, with the random draw of a surprise (SRS FR-SUR-01).
 *
 * <p>Owner: Daria &middot; first needed in iteration 2.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class GameRulesConfig {
    /** Number of pieces each player has (SRS FR-SET-04). */
    public static final int PIECES_PER_PLAYER = 4;
    /** Number of faces of the steps die S (SRS FR-TRN-02). */
    public static final int STEPS_DIE_SIDES = 6;
    /** Number of faces of the Boost die N used in Medium (SRS FR-TRN-02). */
    public static final int BOOST_DIE_SIDES = 3;
    /** Number of faces of the UltraBoost die N used in Hard and for a surprise extra roll (SRS FR-TRN-02). */
    public static final int ULTRABOOST_DIE_SIDES = 6;
    /** Steps-die face that grants an extra roll (SRS FR-TRN-05). */
    public static final int EXTRA_ROLL_FACE = 6;
    /** The n-th consecutive extra-roll face in one turn is cancelled and the turn passes (SRS FR-TRN-06). */
    public static final int MAX_CONSECUTIVE_SIXES = 3;
    /** Squares a piece moves back with the "3 squares back" surprise (Table 4, SRS FR-SUR-01). */
    public static final int SURPRISE_BACK_STEPS = 3;

    private final Map<Difficulty, Integer> questionSteps;
    private final Map<SurpriseType, Integer> surpriseWeights;
    private final Random random;

    /**
     * Creates the rule values with their own random source for surprise draws.
     */
    public GameRulesConfig() {
        this(new Random());
    }

    /**
     * Creates the rule values of Table 3 and Table 4.
     *
     * @param random random source of {@link #drawSurprise()} (a seeded one makes draws reproducible in tests)
     * @throws IllegalArgumentException if random is null
     */
    public GameRulesConfig(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("Random source is required");
        }
        this.random = random;
        Map<Difficulty, Integer> steps = new EnumMap<>(Difficulty.class);
        steps.put(Difficulty.EASY, 1);
        steps.put(Difficulty.MEDIUM, 2);
        steps.put(Difficulty.HARD, 3);
        this.questionSteps = Collections.unmodifiableMap(steps);
        Map<SurpriseType, Integer> weights = new EnumMap<>(SurpriseType.class);
        weights.put(SurpriseType.DIRECT_HOME, 10);
        weights.put(SurpriseType.OPPONENT_BACK, 10);
        weights.put(SurpriseType.RETURN_CASTLE, 10);
        weights.put(SurpriseType.BACK_THREE, 30);
        weights.put(SurpriseType.LOSE_NEXT_TURN, 30);
        weights.put(SurpriseType.EXTRA_ROLL, 10);
        this.surpriseWeights = Collections.unmodifiableMap(weights);
    }

    /**
     * Steps a piece moves after answering a question of this level (Table 3, SRS FR-QST-03):
     * forward if the answer is correct, backward if it is wrong.
     *
     * @param level level of the question square
     * @return 1 for Easy, 2 for Medium, 3 for Hard
     * @throws IllegalArgumentException if level is null
     */
    public int getQuestionSteps(Difficulty level) {
        if (level == null) {
            throw new IllegalArgumentException("Question level is required");
        }
        return questionSteps.get(level);
    }

    /**
     * Probability weight of a surprise effect, in percent (Table 4, SRS FR-SUR-01).
     *
     * @param type the surprise effect
     * @return its weight; all weights add up to 100
     * @throws IllegalArgumentException if type is null
     */
    public int getSurpriseWeight(SurpriseType type) {
        if (type == null) {
            throw new IllegalArgumentException("Surprise type is required");
        }
        return surpriseWeights.get(type);
    }

    /**
     * Draws one surprise effect at random with the probabilities of Table 4 (SRS FR-SUR-01):
     * direct home 10%, opponent setback 10%, return to castle 10%, 3 squares back 30%,
     * lose next turn 30%, extra roll 10%.
     *
     * @return the drawn effect
     */
    public SurpriseType drawSurprise() {
        int total = 0;
        for (int weight : surpriseWeights.values()) {
            total += weight;
        }
        int ticket = random.nextInt(total);
        for (Map.Entry<SurpriseType, Integer> entry : surpriseWeights.entrySet()) {
            ticket -= entry.getValue();
            if (ticket < 0) {
                return entry.getKey();
            }
        }
        throw new IllegalStateException("Surprise weights are empty");
    }
}
