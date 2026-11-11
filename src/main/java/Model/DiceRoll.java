package Model;

/**
 * Immutable result of one roll: S, N and the movement value M.
 *
 * <p>Owner: Daria &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class DiceRoll {
    private final int stepsResult;
    private final Integer specialResult;
    private final RollType rollType;

    /**
     * Creates a roll result.
     *
     * @param stepsResult   result S of the steps die
     * @param specialResult result N of the Boost / UltraBoost die, or null if none was rolled
     * @param rollType      normal roll or surprise extra roll
     * @throws IllegalArgumentException if rollType is null
     */
    public DiceRoll(int stepsResult, Integer specialResult, RollType rollType) {
        if (rollType == null) {
            throw new IllegalArgumentException("Roll type is required");
        }
        this.stepsResult = stepsResult;
        this.specialResult = specialResult;
        this.rollType = rollType;
    }

    /**
     * @return true if the steps die shows the extra-roll face (S = 6, SRS FR-TRN-05)
     */
    public boolean isSix() {
        return stepsResult == GameRulesConfig.EXTRA_ROLL_FACE;
    }

    /**
     * @return result S of the steps die (home-path pieces move by S, SRS FR-MOV-03)
     */
    public int getStepsResult() {
        return stepsResult;
    }

    public int getMovementValue() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * @return true if a Boost / UltraBoost die was rolled together with the steps die
     */
    public boolean isSpecialRoll() {
        return specialResult != null;
    }
}
