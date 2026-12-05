package ModelPackage;

/**
 * Strategy design pattern (GoF): how one roll is made for a difficulty level (SRS FR-TRN-02, FR-TRN-03).
 *
 * <p>Easy rolls only the steps die S ({@link EasyDiceRollStrategy}), Medium adds the Boost die
 * N = 1..3 ({@link MediumDiceRollStrategy}) and Hard adds the UltraBoost die N = 1..6
 * ({@link HardDiceRollStrategy}). {@link GameManager} chooses the strategy once, when the game
 * starts, and calls it on every roll. Turn rules such as the extra roll on S = 6, the third six
 * in a row and the turn order stay in {@link GameManager} and {@link Game}, so they are written
 * once and are the same for every difficulty. A surprise extra roll uses the Hard strategy for
 * that one roll without changing the game's own strategy (SRS FR-SUR-01, FR-SUR-03).</p>
 *
 * <p>Owner: Daria &middot; first needed in iteration 2.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public interface DiceRollStrategy {

    /**
     * Rolls the dice of this strategy.
     *
     * @param rollType {@link RollType#NORMAL}, or {@link RollType#SURPRISE_EXTRA} for the extra roll of a surprise
     * @return the roll: S, and N if this strategy uses a special die
     * @throws IllegalArgumentException if rollType is null
     */
    DiceRoll roll(RollType rollType);
}
