package ModelPackage;

import java.util.Map;

/**
 * Question steps (Table 3) and surprise weights (Table 4).
 *
 * <p>Owner: TBD &middot; first needed in iteration 2.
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

    private Map<Difficulty, Integer> questionSteps;
    private Map<SurpriseType, Integer> surpriseWeights;

    public int getQuestionSteps(Difficulty level) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int getSurpriseWeight(SurpriseType type) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public SurpriseType drawSurprise() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
