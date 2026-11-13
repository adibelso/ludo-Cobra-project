package ModelPackage;

import java.util.List;
import java.util.Map;

/**
 * Per-game question queues; no repeats until a level is used up.
 *
 * <p>Owner: TBD &middot; first needed in iteration 2.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class QuestionDeck {
    private Map<Difficulty, List<Question>> questionsByLevel;
    private Map<Difficulty, List<Integer>> remainingIndices;

    public Question drawQuestion(Difficulty level) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void reshuffle(Difficulty level) {
        // TODO: implement
    }

    public boolean hasQuestions(Difficulty level) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
