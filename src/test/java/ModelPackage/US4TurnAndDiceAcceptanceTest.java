package ModelPackage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Acceptance test US 4 (WORK_PLAN §3): turn and dice behaviour.
 * SRS: FR-TRN-01, FR-TRN-02 (fit criterion), FR-TRN-03 (Easy).
 * FR-TRN-04 to FR-TRN-06 are covered by ExtraRollTest, ThreeSixesTest, NoLegalMoveTurnTest
 * and BoardTest.
 */
class US4TurnAndDiceAcceptanceTest {

    /** Steps die that always shows the given value. */
    private static Random fixed(int value) {
        return new Random() {
            @Override
            public int nextInt(int bound) {
                return value - 1;
            }
        };
    }

    private static Map<PlayerColor, String> threePlayers() {
        Map<PlayerColor, String> players = new LinkedHashMap<>();
        players.put(PlayerColor.RED, "Roni");
        players.put(PlayerColor.GREEN, "Daria");
        players.put(PlayerColor.BLUE, "Adi");
        return players;
    }

    // ----- FR-TRN-01: fixed rotation -----

    @Test
    void turnsRotateInEntryOrderAndWrapAround() {
        // With all pieces in the castle a 1 is never playable, so every roll passes the turn.
        GameManager manager = new GameManager(fixed(1));
        Game game = manager.startGame(new GameSetting(Difficulty.EASY, threePlayers()));

        StringBuilder order = new StringBuilder();
        for (int roll = 0; roll < 7; roll++) {
            order.append(game.getCurrentPlayer().getName()).append(' ');
            manager.rollDice();
        }
        assertEquals("Roni Daria Adi Roni Daria Adi Roni ", order.toString());
    }

    // ----- FR-TRN-02: fair steps die, fit criterion -----

    @Test
    void stepsDieFacesAreWithinTenPercentOverSixThousandRolls() {
        for (long seed : List.of(1L, 2L, 3L)) {
            Dice die = new Dice(DiceType.STEPS, 6, new Random(seed));
            int[] counts = new int[7];
            for (int roll = 0; roll < 6000; roll++) {
                int value = die.roll();
                assertTrue(value >= 1 && value <= 6, "face out of range: " + value);
                counts[value]++;
            }
            for (int face = 1; face <= 6; face++) {
                assertTrue(counts[face] >= 900 && counts[face] <= 1100,
                        "seed " + seed + ", face " + face + " appeared " + counts[face] + " times");
            }
        }
    }

    @Test
    void gameDieAlsoMeetsTheFitCriterion() {
        // Same check through GameManager's own steps die; seeded so the test is repeatable.
        int[] counts = new int[7];
        Map<PlayerColor, String> players = threePlayers();
        GameManager manager = new GameManager(new Random(2026));
        Game game = manager.startGame(new GameSetting(Difficulty.EASY, players));
        for (int roll = 0; roll < 6000; roll++) {
            if (game.getTurnStatus() != TurnStatus.AWAITING_ROLL || game.isFinished()) {
                game = manager.startGame(new GameSetting(Difficulty.EASY, players));
            }
            counts[manager.rollDice().getStepsResult()]++;
        }
        for (int face = 1; face <= 6; face++) {
            assertTrue(counts[face] >= 900 && counts[face] <= 1100,
                    "face " + face + " appeared " + counts[face] + " times");
        }
    }

    // ----- FR-TRN-03: in Easy, M = S -----

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5, 6})
    void easyMovementValueEqualsTheStepsDie(int steps) {
        GameManager manager = new GameManager(fixed(steps));
        manager.startGame(new GameSetting(Difficulty.EASY, threePlayers()));
        DiceRoll roll = manager.rollDice();
        assertEquals(steps, roll.getStepsResult());
        assertEquals(steps, roll.getMovementValue());
    }
}
