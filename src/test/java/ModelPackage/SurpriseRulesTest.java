package ModelPackage;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Rule values of Table 3 and Table 4 (SRS FR-QST-03, FR-SUR-01) and the lose-next-turn mark of
 * a player (SRS FR-SUR-04).
 */
class SurpriseRulesTest {

    private static final int DRAWS = 100_000;

    @Test
    void surpriseWeightsFollowTable4AndAddUpTo100() {
        GameRulesConfig rules = new GameRulesConfig(new Random(1));

        assertEquals(10, rules.getSurpriseWeight(SurpriseType.DIRECT_HOME));
        assertEquals(10, rules.getSurpriseWeight(SurpriseType.OPPONENT_BACK));
        assertEquals(10, rules.getSurpriseWeight(SurpriseType.RETURN_CASTLE));
        assertEquals(30, rules.getSurpriseWeight(SurpriseType.BACK_THREE));
        assertEquals(30, rules.getSurpriseWeight(SurpriseType.LOSE_NEXT_TURN));
        assertEquals(10, rules.getSurpriseWeight(SurpriseType.EXTRA_ROLL));
        int total = 0;
        for (SurpriseType type : SurpriseType.values()) {
            total += rules.getSurpriseWeight(type);
        }
        assertEquals(100, total);
    }

    @Test
    void drawnSurprisesMatchTheirProbabilitiesWithinTenPercent() {
        GameRulesConfig rules = new GameRulesConfig(new Random(2026));
        Map<SurpriseType, Integer> counts = new EnumMap<>(SurpriseType.class);
        for (int draw = 0; draw < DRAWS; draw++) {
            counts.merge(rules.drawSurprise(), 1, Integer::sum);
        }

        for (SurpriseType type : SurpriseType.values()) {
            double expected = DRAWS * rules.getSurpriseWeight(type) / 100.0;
            int actual = counts.getOrDefault(type, 0);
            assertTrue(Math.abs(actual - expected) <= expected * 0.10,
                    type + " drawn " + actual + " times, expected about " + expected);
        }
    }

    @Test
    void questionStepsFollowTable3() {
        GameRulesConfig rules = new GameRulesConfig(new Random(1));

        assertEquals(1, rules.getQuestionSteps(Difficulty.EASY));
        assertEquals(2, rules.getQuestionSteps(Difficulty.MEDIUM));
        assertEquals(3, rules.getQuestionSteps(Difficulty.HARD));
        assertThrows(IllegalArgumentException.class, () -> rules.getQuestionSteps(null));
    }

    @Test
    void lostTurnIsMarkedAndUsedUpOnce() {
        Player player = new Player("red", PlayerColor.RED);
        assertFalse(player.isSkippingNextTurn());

        player.markSkipNextTurn();

        assertTrue(player.isSkippingNextTurn());
        assertTrue(player.consumeSkippedTurn());
        assertFalse(player.consumeSkippedTurn(), "only one turn is lost");
        assertFalse(player.isSkippingNextTurn());
    }
}
