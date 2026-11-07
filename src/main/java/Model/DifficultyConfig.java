package Model;

import java.util.List;
import java.util.Map;

/**
 * All per-difficulty parameters (Table 2 of the SRS).
 *
 * <p>Owner: Alina &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class DifficultyConfig {
    private Difficulty difficulty;
    private List<Integer> trackLengths;
    private int homePathLength;
    private int safeSquareCount;
    private int arrowSquareCount;
    private Map<Difficulty, Integer> questionCounts;
    private int surpriseSquareCount;
    private List<DiceType> diceTypes;

    public static DifficultyConfig forDifficulty(Difficulty level) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int getTrackCount() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int getTotalTrackLength() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int getQuestionCount(Difficulty level) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public boolean usesDie(DiceType type) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
