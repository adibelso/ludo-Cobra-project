
package ModelPackage;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Stores and validates the settings for a new game.
 * SRS: FR-SET-01, FR-SET-02, FR-SET-03.
 */
public class GameSetting {

    private final Difficulty difficulty;
    private final Map<PlayerColor, String> playerNamesByColor;

    /**
     * Creates game settings while preserving player entry order.
     */
    public GameSetting(
            Difficulty difficulty,
            Map<PlayerColor, String> playerNamesByColor) {

        this.difficulty = difficulty;

        this.playerNamesByColor = playerNamesByColor == null
                ? new LinkedHashMap<>()
                : new LinkedHashMap<>(playerNamesByColor);
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public Map<PlayerColor, String> getPlayerNamesByColor() {
        return Collections.unmodifiableMap(playerNamesByColor);
    }

    public int getPlayerCount() {
        return playerNamesByColor.size();
    }

    /**
     * Returns true if the settings satisfy FR-SET-01 to FR-SET-03.
     */
    public boolean validate() {

        // A difficulty must be selected.
        if (difficulty == null) {
            return false;
        }

        // A game requires 2-4 players.
        if (getPlayerCount() < 2 || getPlayerCount() > 4) {
            return false;
        }

        Set<String> usedNames = new HashSet<>();

        for (Map.Entry<PlayerColor, String> entry
                : playerNamesByColor.entrySet()) {

            if (entry.getKey() == null || entry.getValue() == null) {
                return false;
            }

            String name = entry.getValue();

            // Names must contain 1-15 characters.
            if (name.isBlank() || name.codePointCount(0, name.length()) > 15) {
                return false;
            }

            // Names must be unique, ignoring case.
            String normalizedName =
                    name.strip().toLowerCase(Locale.ROOT);

            if (!usedNames.add(normalizedName)) {
                return false;
            }
        }

        return true;
    }
}
