package ModelPackage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Iteration 2, Strategy pattern for the dice (SRS FR-TRN-02, FR-TRN-03): each difficulty has its
 * own dice strategy, GameManager chooses it when the game starts, and every die is fair.
 */
class DiceRollStrategyTest {

    /** SDP §5.3.4: dice fairness is checked over 6,000 rolls. */
    private static final int FAIRNESS_ROLLS = 6000;
    /** Every face must appear within ±10% of its expected count. */
    private static final double FAIRNESS_TOLERANCE = 0.10;
    private static final int RANGE_ROLLS = 1000;

    @Test
    void easyRollsOnlyTheStepsDieAndMovesByS() {
        DiceRollStrategy strategy = new EasyDiceRollStrategy(new Random(1));
        for (int i = 0; i < RANGE_ROLLS; i++) {
            DiceRoll roll = strategy.roll(RollType.NORMAL);
            assertInRange(roll.getStepsResult(), GameRulesConfig.STEPS_DIE_SIDES);
            assertNull(roll.getSpecialResult());
            assertFalse(roll.isSpecialRoll());
            assertEquals(roll.getStepsResult(), roll.getMovementValue(), "Easy: M = S");
        }
    }

    @Test
    void mediumRollsStepsAndBoostDie() {
        DiceRollStrategy strategy = new MediumDiceRollStrategy(new Random(2));
        for (int i = 0; i < RANGE_ROLLS; i++) {
            DiceRoll roll = strategy.roll(RollType.NORMAL);
            assertInRange(roll.getStepsResult(), GameRulesConfig.STEPS_DIE_SIDES);
            assertTrue(roll.isSpecialRoll());
            assertInRange(roll.getSpecialResult(), GameRulesConfig.BOOST_DIE_SIDES);
            assertEquals(roll.getStepsResult() * (roll.getSpecialResult() - 1), roll.getMovementValue(),
                    "Medium: M = S x (N - 1)");
        }
    }

    @Test
    void hardRollsStepsAndUltraBoostDie() {
        DiceRollStrategy strategy = new HardDiceRollStrategy(new Random(3));
        for (int i = 0; i < RANGE_ROLLS; i++) {
            DiceRoll roll = strategy.roll(RollType.NORMAL);
            assertInRange(roll.getStepsResult(), GameRulesConfig.STEPS_DIE_SIDES);
            assertTrue(roll.isSpecialRoll());
            assertInRange(roll.getSpecialResult(), GameRulesConfig.ULTRABOOST_DIE_SIDES);
            assertEquals(roll.getStepsResult() * (roll.getSpecialResult() - 1), roll.getMovementValue(),
                    "Hard: M = S x (N - 1)");
        }
    }

    @Test
    void stepsDieIsFair() {
        DiceRollStrategy strategy = new EasyDiceRollStrategy(new Random(11));
        int[] counts = new int[GameRulesConfig.STEPS_DIE_SIDES + 1];
        for (int i = 0; i < FAIRNESS_ROLLS; i++) {
            counts[strategy.roll(RollType.NORMAL).getStepsResult()]++;
        }
        assertFair(counts, GameRulesConfig.STEPS_DIE_SIDES, "steps die");
    }

    @Test
    void boostDieIsFair() {
        DiceRollStrategy strategy = new MediumDiceRollStrategy(new Random(12));
        int[] counts = new int[GameRulesConfig.BOOST_DIE_SIDES + 1];
        for (int i = 0; i < FAIRNESS_ROLLS; i++) {
            counts[strategy.roll(RollType.NORMAL).getSpecialResult()]++;
        }
        assertFair(counts, GameRulesConfig.BOOST_DIE_SIDES, "Boost die");
    }

    @Test
    void ultraBoostDieIsFair() {
        DiceRollStrategy strategy = new HardDiceRollStrategy(new Random(13));
        int[] counts = new int[GameRulesConfig.ULTRABOOST_DIE_SIDES + 1];
        for (int i = 0; i < FAIRNESS_ROLLS; i++) {
            counts[strategy.roll(RollType.NORMAL).getSpecialResult()]++;
        }
        assertFair(counts, GameRulesConfig.ULTRABOOST_DIE_SIDES, "UltraBoost die");
    }

    @Test
    void everyStrategyKeepsTheRollType() {
        for (DiceRollStrategy strategy : new DiceRollStrategy[]{
                new EasyDiceRollStrategy(new Random(4)),
                new MediumDiceRollStrategy(new Random(5)),
                new HardDiceRollStrategy(new Random(6))}) {
            assertEquals(RollType.NORMAL, strategy.roll(RollType.NORMAL).getRollType());
            assertEquals(RollType.SURPRISE_EXTRA, strategy.roll(RollType.SURPRISE_EXTRA).getRollType());
            assertThrows(IllegalArgumentException.class, () -> strategy.roll(null));
        }
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void gameManagerChoosesTheStrategyOfTheDifficulty(Difficulty difficulty) {
        GameManager manager = new GameManager(new Random(7));
        manager.startGame(settings(difficulty));

        Class<? extends DiceRollStrategy> expected = switch (difficulty) {
            case EASY -> EasyDiceRollStrategy.class;
            case MEDIUM -> MediumDiceRollStrategy.class;
            case HARD -> HardDiceRollStrategy.class;
        };
        assertInstanceOf(expected, manager.getDiceStrategy());
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void rollDiceUsesTheDiceOfTheGame(Difficulty difficulty) {
        GameManager manager = new GameManager(new Random(8));
        manager.startGame(settings(difficulty));

        DiceRoll roll = manager.rollDice();

        assertEquals(RollType.NORMAL, roll.getRollType());
        assertInRange(roll.getStepsResult(), GameRulesConfig.STEPS_DIE_SIDES);
        switch (difficulty) {
            case EASY -> assertNull(roll.getSpecialResult());
            case MEDIUM -> assertInRange(roll.getSpecialResult(), GameRulesConfig.BOOST_DIE_SIDES);
            case HARD -> assertInRange(roll.getSpecialResult(), GameRulesConfig.ULTRABOOST_DIE_SIDES);
        }
    }

    @Test
    void newGameReplacesTheStrategyOfThePreviousGame() {
        GameManager manager = new GameManager(new Random(9));
        manager.startGame(settings(Difficulty.HARD));
        assertInstanceOf(HardDiceRollStrategy.class, manager.getDiceStrategy());

        manager.startGame(settings(Difficulty.EASY));

        assertInstanceOf(EasyDiceRollStrategy.class, manager.getDiceStrategy());
        assertNull(manager.rollDice().getSpecialResult());
    }

    // ----- helpers -----

    private static void assertInRange(Integer value, int sides) {
        assertNotNull(value);
        assertTrue(value >= 1 && value <= sides, "face " + value + " outside 1.." + sides);
    }

    private static void assertFair(int[] counts, int sides, String die) {
        double expected = (double) FAIRNESS_ROLLS / sides;
        for (int face = 1; face <= sides; face++) {
            double deviation = Math.abs(counts[face] - expected) / expected;
            assertTrue(deviation <= FAIRNESS_TOLERANCE,
                    die + " face " + face + " appeared " + counts[face] + " times, expected about " + expected);
        }
        assertEquals(0, counts[0], die + " never shows 0");
    }

    private static GameSetting settings(Difficulty difficulty) {
        Map<PlayerColor, String> players = new LinkedHashMap<>();
        players.put(PlayerColor.RED, "red");
        players.put(PlayerColor.GREEN, "green");
        return new GameSetting(difficulty, players);
    }
}
