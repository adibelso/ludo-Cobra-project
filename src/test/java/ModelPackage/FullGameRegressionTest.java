package ModelPackage;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Complete boosted games through the same actions as the controller. Complements the Easy
 * acceptance games with questions, surprise choices and turn resumption (FR-TRN-04–06,
 * FR-QST-01–04, FR-SUR-01–04 and FR-END-01–03).
 */
class FullGameRegressionTest {
    private static final List<Question> QUESTIONS = List.of(
            new Question(1, "One plus one?", Difficulty.EASY, List.of("1", "2", "3", "4"), 1),
            new Question(2, "Three times four?", Difficulty.MEDIUM, List.of("7", "9", "12", "16"), 2),
            new Question(3, "Five squared?", Difficulty.HARD, List.of("25", "10", "15", "20"), 0));

    @ParameterizedTest
    @CsvSource({"MEDIUM, 2", "MEDIUM, 3", "MEDIUM, 4", "HARD, 2", "HARD, 3", "HARD, 4"})
    void boostedGameResumesAfterSpecialSquaresAndRanksEveryPlayer(Difficulty difficulty, int count) {
        Map<PlayerColor, String> players = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            players.put(PlayerColor.values()[i], "Player " + (i + 1));
        }
        GameManager manager = new GameManager(new Random(count), new GameRulesConfig(new Random(42)),
                () -> QUESTIONS, record -> fail("Regression games must not save history"));
        Game game = manager.startGame(new GameSetting(difficulty, players));

        // startGame randomizes placement independently of the dice. Keep the real routes and
        // capture listener, but use a reproducible layout generated for the same difficulty.
        Board layout = new BoardFactory(new Random(42)).createBoard(DifficultyConfig.forDifficulty(difficulty));
        layout.getAllSquares().forEach(game.getBoard()::replaceSquare);
        Random choices = new Random(99);
        int actions = 0;
        int correctAnswers = 0;
        int wrongAnswers = 0;
        int surprises = 0;
        while (!game.isFinished()) {
            assertTrue(++actions < 200_000, "Game stalled at " + game.getTurnStatus());
            switch (game.getTurnStatus()) {
                case AWAITING_ROLL -> {
                    boolean bonus = game.isSurpriseRollDue();
                    DiceRoll roll = manager.rollDice();
                    assertEquals(bonus ? RollType.SURPRISE_EXTRA : RollType.NORMAL, roll.getRollType());
                }
                case AWAITING_MOVE -> {
                    List<Move> moves = manager.getLegalMoves();
                    assertFalse(moves.isEmpty());
                    if (moves.stream().anyMatch(Move::isPartial)) {
                        assertTrue(moves.stream().allMatch(Move::isPartial), "A full move takes priority");
                    }
                    manager.executeMove(moves.get(choices.nextInt(moves.size())));
                }
                case AWAITING_ANSWER -> {
                    assertNotNull(manager.getQuestionPlayer());
                    List<String> options = manager.getDisplayedAnswers();
                    assertEquals(4, options.size());
                    int right = options.indexOf(manager.getPendingQuestion().getCorrectAnswer());
                    assertTrue(right >= 0);
                    // Strict alternation can bounce forever between two same-level squares.
                    boolean correct = choices.nextBoolean();
                    if (correct) {
                        correctAnswers++;
                    } else {
                        wrongAnswers++;
                    }
                    assertEquals(correct, manager.answerQuestion(correct ? right : (right + 1) % 4));
                }
                case AWAITING_TARGET -> {
                    List<Piece> targets = manager.getSurpriseTargets();
                    assertFalse(targets.isEmpty());
                    Piece target = targets.get(choices.nextInt(targets.size()));
                    assertNotSame(game.getCurrentPlayer(), game.getOwner(target));
                    manager.chooseSurpriseTarget(target);
                }
                case RESOLVING -> fail("An action returned without resolving the turn");
            }
            while (manager.pollSurprise() != null) {
                surprises++;
            }
            manager.pollNotices();
        }

        assertTrue(correctAnswers > 0 && wrongAnswers > 0, "Exercise both answer outcomes");
        assertTrue(surprises > 0, "Exercise a surprise during the game");
        List<Player> ranks = game.getFinishingOrder();
        assertEquals(count, ranks.size());
        assertEquals(new HashSet<>(game.getPlayers()), new HashSet<>(ranks));
        for (int i = 0; i < count; i++) {
            assertEquals(i < count - 1, ranks.get(i).hasFinished(game.getBoard()), "Rank " + (i + 1));
        }
        assertThrows(IllegalStateException.class, manager::rollDice);
    }
}
