package ModelPackage;

import java.util.Random;

/**
 * Concrete strategy for Hard (SRS FR-TRN-02, FR-TRN-03): the steps die S and the UltraBoost die
 * N = 1..6 are rolled together, so M = S &times; (N &minus; 1). Also used for the extra roll of a
 * surprise in Medium and Hard (SRS FR-SUR-01, FR-SUR-03).
 *
 * <p>Owner: Daria &middot; first needed in iteration 2.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
final class HardDiceRollStrategy implements DiceRollStrategy {
    private final Dice stepsDie;
    private final Dice ultraBoostDie;

    /**
     * Configures the regular and UltraBoost dice.
     *
     * @param random random source of both dice (a seeded one makes rolls reproducible in tests)
     * @throws IllegalArgumentException if random is null
     */
    HardDiceRollStrategy(Random random) {
        this.stepsDie = new Dice(DiceType.STEPS, GameRulesConfig.STEPS_DIE_SIDES, random);
        this.ultraBoostDie = new Dice(DiceType.ULTRABOOST, GameRulesConfig.ULTRABOOST_DIE_SIDES, random);
    }

    /**
     * Generates one roll without moving a piece.
     *
     * @param rollType normal or surprise roll
     * @return values of the dice required for this roll
     */
    @Override
    public DiceRoll roll(RollType rollType) {
        int steps = stepsDie.roll();
        return new DiceRoll(steps, ultraBoostDie.roll(), rollType);
    }
}
