
package ModelPackage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class DiceRollTest {

    // FR-TRN-03: Easy difficulty uses M = S.
    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5, 6})
    void easyMovementEqualsSteps(int steps) {
        DiceRoll roll =
                new DiceRoll(steps, null, RollType.NORMAL);

        assertEquals(steps, roll.getStepsResult());
        assertEquals(steps, roll.getMovementValue());
        assertFalse(roll.isSpecialRoll());
    }

    // FR-TRN-03: Medium/Hard use M = S * (N - 1).
    @ParameterizedTest
    @CsvSource({
        "4, 3, 8",
        "4, 1, 0",
        "6, 6, 30",
        "3, 2, 3",
        "1, 6, 5"
    })
    void boostedMovementUsesMultiplier(
            int steps, int special, int expected) {

        DiceRoll roll =
                new DiceRoll(steps, special, RollType.NORMAL);

        assertEquals(expected, roll.getMovementValue());
        assertTrue(roll.isSpecialRoll());
    }

    // FR-TRN-05: Rolling 6 counts as a six,
    // even when the movement multiplier gives M = 0.
    @Test
    void rollingSixWithZeroMovementStillCountsAsSix() {
        DiceRoll roll =
                new DiceRoll(6, 1, RollType.NORMAL);

        assertEquals(0, roll.getMovementValue());
        assertTrue(roll.isSix());
    }
}
