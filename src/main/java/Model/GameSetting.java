package Model;

import java.util.Map;

/**
 * Choices made on the setup screen; validated before a game starts.
 *
 * <p>Owner: Alina &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class GameSetting {
    private Difficulty difficulty;
    private Map<PlayerColor, String> playerNamesByColor;

    public boolean validate() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int getPlayerCount() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
