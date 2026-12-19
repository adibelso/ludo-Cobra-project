package ModelPackage;

import java.util.Random;

/**
 * Concrete strategy for Easy (SRS FR-TRN-02, FR-TRN-03): only the steps die S is rolled, so M = S.
 *
 * <p>Owner: Daria &middot; first needed in iteration 2.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
final class EasyDiceRollStrategy implements DiceRollStrategy {
    private final Dice stepsDie;

    /**
     * Configures the regular die for Easy games.
     *
     * @param random random source of the die (a seeded one makes rolls reproducible in tests)
     * @throws IllegalArgumentException if random is null
     */
    EasyDiceRollStrategy(Random random) {
        this.stepsDie = new Dice(DiceType.STEPS, GameRulesConfig.STEPS_DIE_SIDES, random);
    }

    /**
     * Generates one roll without moving a piece.
     *
     * @param rollType normal or surprise roll
     * @return values of the dice required for this roll
     */
    @Override
    public DiceRoll roll(RollType rollType) {
        return new DiceRoll(stepsDie.roll(), null, rollType);
    }
}
