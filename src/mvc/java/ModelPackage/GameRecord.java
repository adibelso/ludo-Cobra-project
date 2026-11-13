package ModelPackage;

import java.time.LocalDateTime;
import java.util.List;

/**
 * One completed game as a history row (CSV).
 *
 * <p>Owner: Alina &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class GameRecord {
    private String gameId;
    private Difficulty difficulty;
    private LocalDateTime timestamp;
    private List<String> rankedPlayerNames;
    private long durationSeconds;

    public static GameRecord fromGame(Game game) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public String toCsvRow() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public static GameRecord fromCsvRow(String row) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
