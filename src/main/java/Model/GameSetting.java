package Model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Choices made on the setup screen; validated before a game starts.
 *
 * <p>Owner: Alina &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class GameSetting {
    private Difficulty difficulty;
    /** Insertion-ordered: iteration order = order in which players were entered (turn order). */
    private Map<PlayerColor, String> playerNamesByColor = new LinkedHashMap<>();

    /**
     * @return the chosen difficulty level
     */
    public Difficulty getDifficulty() {
        return difficulty;
    }

    /**
     * @return read-only view of player names by colour, in the order the players were entered
     */
    public Map<PlayerColor, String> getPlayerNamesByColor() {
        return Collections.unmodifiableMap(playerNamesByColor);
    }

    public boolean validate() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int getPlayerCount() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
