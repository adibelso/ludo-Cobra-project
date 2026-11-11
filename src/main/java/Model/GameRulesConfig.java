package Model;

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
