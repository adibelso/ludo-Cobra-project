package ModelPackage;

import java.util.Random;

/**
 * Concrete strategy for Medium (SRS FR-TRN-02, FR-TRN-03): the steps die S and the Boost die
 * N = 1..3 are rolled together, so M = S &times; (N &minus; 1).
 *
 * <p>Owner: Daria &middot; first needed in iteration 2.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
final class MediumDiceRollStrategy implements DiceRollStrategy {
    private final Dice stepsDie;
    private final Dice boostDie;

    /**
     * Configures the regular and Boost dice.
     *
     * @param random random source of both dice (a seeded one makes rolls reproducible in tests)
     * @throws IllegalArgumentException if random is null
     */
    MediumDiceRollStrategy(Random random) {
        this.stepsDie = new Dice(DiceType.STEPS, GameRulesConfig.STEPS_DIE_SIDES, random);
        this.boostDie = new Dice(DiceType.BOOST, GameRulesConfig.BOOST_DIE_SIDES, random);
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
        return new DiceRoll(steps, boostDie.roll(), rollType);
    }
}
