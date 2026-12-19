package ModelPackage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Question squares played through {@link GameManager} (SRS FR-QST-01 to FR-QST-06, FR-CAP-08,
 * NFR-SEC-03, Table 3). The dice are fixed by a scripted random source and the bank is given by
 * the test. Red's piece stands on red route index 20 and a roll of S = 3 brings it onto a question
 * square at index 23.
 */
class QuestionFlowTest {

    private static final int START = 20;
    private static final int QUESTION = 23;
    private static final String RIGHT = "right";

    // ----- FR-QST-01: landing asks a question of the square's level -----

    /** FR-CAP-08 / FR-QST-04: capture first, then activate the adjacent surprise once. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void captureAndAnswerOntoAdjacentSurpriseReturnsOnlyTheMover(boolean correct) {
        GameRulesConfig rules = new GameRulesConfig() {
            @Override public SurpriseType drawSurprise() {
                return SurpriseType.RETURN_CASTLE;
            }
        };
        Setup s = new Setup(Difficulty.EASY, bank(Difficulty.EASY), rules, 2);
        Piece victim = s.green.getPieces().get(0);
        s.placeOnRedIndex(victim, PlayerColor.GREEN, QUESTION);
        Square next = s.board.getSquareAt(PlayerColor.RED, QUESTION + (correct ? 1 : -1));
        s.board.replaceSquare(new SurpriseSquare(next.getId(), next.getRow(), next.getColumn()));

        s.rollAndMove();
        assertTrue(victim.isInCastle());
        assertEquals(TurnStatus.AWAITING_ANSWER, s.game.getTurnStatus());
        assertEquals(QUESTION, s.piece.getPathIndex());
        assertNull(s.manager.pollSurprise());

        assertEquals(correct, s.manager.answerQuestion(s.displayedIndex(correct)));
        assertEquals(SurpriseType.RETURN_CASTLE, s.manager.pollSurprise());
        assertNull(s.manager.pollSurprise());
        assertTrue(s.piece.isInCastle());
        assertNull(s.manager.getPendingQuestion());
        assertSame(s.green, s.game.getCurrentPlayer());
        assertEquals(TurnStatus.AWAITING_ROLL, s.game.getTurnStatus());
    }

    @Test
    void landingOnAQuestionSquareWaitsForAnAnswer() {
        Setup s = new Setup(Difficulty.MEDIUM, bank(Difficulty.values()), 2);

        s.rollAndMove();

        assertEquals(TurnStatus.AWAITING_ANSWER, s.game.getTurnStatus());
        assertEquals(Difficulty.MEDIUM, s.manager.getPendingQuestion().getLevel());
        assertSame(s.red, s.game.getCurrentPlayer());
        assertSame(s.red, s.manager.getQuestionPlayer());
        assertEquals(new HashSet<>(s.manager.getPendingQuestion().getAnswers()),
                new HashSet<>(s.manager.getDisplayedAnswers()));
        assertThrows(IllegalStateException.class, s.manager::rollDice, "no roll before the answer");
    }

    @Test
    void noPendingQuestionOutsideAnAnswerStep() {
        Setup s = new Setup(Difficulty.MEDIUM, bank(Difficulty.values()), 2);

        assertNull(s.manager.getPendingQuestion());
        assertNull(s.manager.getQuestionPlayer());
        assertTrue(s.manager.getDisplayedAnswers().isEmpty());
        assertThrows(IllegalStateException.class, () -> s.manager.answerQuestion(0));
    }

    // ----- FR-QST-03 / Table 3: correct moves forward, wrong moves back -----

    @Test
    void correctAnswerMovesForwardByTheLevelSteps() {
        Setup s = new Setup(Difficulty.MEDIUM, bank(Difficulty.values()), 2);
        s.rollAndMove();

        assertTrue(s.manager.answerQuestion(s.displayedIndex(true)));

        assertEquals(QUESTION + 2, s.piece.getPathIndex(), "Medium: 2 squares forward");
        assertSame(s.green, s.game.getCurrentPlayer(), "S = 3: the turn passes");
        assertEquals(TurnStatus.AWAITING_ROLL, s.game.getTurnStatus());
        assertTrue(s.manager.pollNotices().stream().anyMatch(n -> n.startsWith("Correct!") && n.endsWith("moves forward 2 squares.")));
    }

    @Test
    void wrongAnswerMovesBackAndNamesTheCorrectAnswer() {
        Setup s = new Setup(Difficulty.HARD, bank(Difficulty.values()), 2);
        s.rollAndMove();

        assertFalse(s.manager.answerQuestion(s.displayedIndex(false)));

        assertEquals(QUESTION - 3, s.piece.getPathIndex(), "Hard: 3 squares back");
        assertSame(s.green, s.game.getCurrentPlayer());
        assertTrue(s.manager.pollNotices().stream().anyMatch(n -> n.contains("correct answer was: " + RIGHT)));
    }

    @Test
    void confirmationRevealsOnlyTheResolvedQuestionWhenTheNextOneOpens() {
        Setup s = new Setup(Difficulty.MEDIUM, bank(Difficulty.values()), 2);
        s.makeQuestion(QUESTION + 2, Difficulty.EASY);
        s.rollAndMove();
        assertEquals(Difficulty.MEDIUM, s.manager.getQuestionPrompt().level());
        assertEquals(s.manager.getPendingQuestion().getText(), s.manager.getQuestionPrompt().text());
        GameManager.AnswerResult result = s.manager.confirmAnswer(s.displayedIndex(true));
        assertTrue(result.correct());
        assertEquals(RIGHT, result.answer());
        assertEquals(Difficulty.EASY, s.manager.getQuestionPrompt().level());
    }

    @Test
    void incorrectConfirmationReturnsFeedbackOnce() {
        Setup s = new Setup(Difficulty.HARD, bank(Difficulty.values()), 2);
        s.rollAndMove();
        GameManager.AnswerResult result = s.manager.confirmAnswer(s.displayedIndex(false));
        assertFalse(result.correct());
        assertEquals(RIGHT, result.answer());
        assertThrows(IllegalStateException.class, s.manager::getQuestionPrompt);
        assertThrows(IllegalStateException.class, () -> s.manager.confirmAnswer(0));
    }

    @Test
    void easyQuestionMovesOneSquare() {
        Setup s = new Setup(Difficulty.EASY, bank(Difficulty.values()), 2);
        s.rollAndMove();

        s.manager.answerQuestion(s.displayedIndex(true));

        assertEquals(QUESTION + 1, s.piece.getPathIndex());
    }

    @ParameterizedTest
    @CsvSource({"EASY, false, -1", "MEDIUM, false, -2", "HARD, true, 3"})
    void confirmedAnswerMovesOnceByTheSquareLevel(Difficulty level, boolean correct, int delta) {
        Setup s = new Setup(level, bank(Difficulty.values()), 2);
        s.rollAndMove();
        int choice = s.displayedIndex(correct);
        assertEquals(level, s.manager.getPendingQuestion().getLevel());
        assertEquals(4, s.manager.getDisplayedAnswers().size());
        assertTrue(s.manager.pollNotices().stream().noneMatch(n -> n.contains(RIGHT)));

        assertEquals(correct, s.manager.answerQuestion(choice));

        assertEquals(QUESTION + delta, s.piece.getPathIndex());
        assertTrue(s.manager.getDisplayedAnswers().isEmpty());
        assertThrows(IllegalStateException.class, () -> s.manager.answerQuestion(choice));
        assertEquals(QUESTION + delta, s.piece.getPathIndex());
        assertSame(s.green, s.game.getCurrentPlayer());
    }

    @Test
    void answerAfterASixKeepsTheExtraRoll() {
        Setup s = new Setup(Difficulty.MEDIUM, bank(Difficulty.values()), 5);
        s.piece.moveTo(QUESTION - 6);
        s.rollAndMove();

        s.manager.answerQuestion(s.displayedIndex(true));

        assertSame(s.red, s.game.getCurrentPlayer(), "S = 6: red rolls again");
        assertEquals(TurnStatus.AWAITING_ROLL, s.game.getTurnStatus());
    }

    @Test
    void answerMustBeOneOfTheDisplayedAnswers() {
        Setup s = new Setup(Difficulty.MEDIUM, bank(Difficulty.values()), 2);
        s.rollAndMove();

        List<String> displayed = s.manager.getDisplayedAnswers();
        assertThrows(IllegalArgumentException.class, () -> s.manager.answerQuestion(4));
        assertThrows(IllegalArgumentException.class, () -> s.manager.answerQuestion(-1));
        assertEquals(TurnStatus.AWAITING_ANSWER, s.game.getTurnStatus(), "still waiting");
        assertEquals(displayed, s.manager.getDisplayedAnswers());
        assertSame(s.red, s.manager.getQuestionPlayer());
        assertEquals(QUESTION, s.piece.getPathIndex());
    }

    // ----- FR-CAP-08: capture first, then the question -----

    @ParameterizedTest
    @ValueSource(ints = {0, 2, -2})
    void captureHappensBeforeTheQuestion(int offset) {
        Setup s = new Setup(Difficulty.MEDIUM, bank(Difficulty.values()), 2);
        // Zero tests the initial landing. A medium answer moves two squares in either direction.
        if (offset != 0) {
            s.makeQuestion(QUESTION + offset, Difficulty.EASY);
        }
        Piece victim = s.green.getPieces().get(0);
        s.placeOnRedIndex(victim, PlayerColor.GREEN, QUESTION + offset);
        // Observe the capture directly because GameManager publishes its events after resolution.
        List<Piece> captured = new ArrayList<>();
        s.board.setCaptureListener((game, piece) -> {
            assertTrue(piece.isInCastle());
            assertNull(s.manager.getPendingQuestion(), "The landing question must wait for capture");
            captured.add(piece);
        });

        s.rollAndMove();
        if (offset != 0) {
            s.manager.answerQuestion(s.displayedIndex(offset > 0));
        }

        assertEquals(List.of(victim), captured);
        assertEquals(TurnStatus.AWAITING_ANSWER, s.game.getTurnStatus());
        assertEquals(offset == 0 ? Difficulty.MEDIUM : Difficulty.EASY, s.manager.getPendingQuestion().getLevel());
    }

    @Test
    void wrongAnswerKeepsTheOriginalCaptureAndCapturesAgainOnLanding() {
        Setup s = new Setup(Difficulty.MEDIUM, bank(Difficulty.values()), 2);
        Piece first = s.green.getPieces().get(0);
        Piece second = s.green.getPieces().get(1);
        s.placeOnRedIndex(first, PlayerColor.GREEN, QUESTION);
        s.placeOnRedIndex(second, PlayerColor.GREEN, QUESTION - 2);
        Square destination = s.board.getSquareAt(PlayerColor.RED, QUESTION - 2);
        s.board.replaceSquare(new RegularSquare(destination.getId(), destination.getRow(), destination.getColumn()));

        s.rollAndMove();
        assertTrue(first.isInCastle());
        assertFalse(second.isInCastle(), "Passing over the second opponent must not capture it");
        assertFalse(s.manager.answerQuestion(s.displayedIndex(false)));

        assertEquals(QUESTION - 2, s.piece.getPathIndex());
        assertTrue(first.isInCastle(), "A wrong answer must not reverse the first capture");
        assertTrue(second.isInCastle());
        assertSame(s.green, s.game.getCurrentPlayer());
        for (int steps = 1; steps <= 6; steps++) {
            List<Move> moves = s.board.getLegalMoves(s.game, new DiceRoll(steps, null, RollType.NORMAL));
            assertEquals(steps == 6, moves.stream().anyMatch(m -> m.getPiece() == first && m.isCastleExit()));
        }
    }

    @Test
    void eachNewQuestionLandingStillActivatesAfterTwentyAnswers() {
        Setup s = new Setup(Difficulty.EASY, bank(Difficulty.values()), 2);
        s.makeQuestion(QUESTION + 1, Difficulty.EASY);
        s.rollAndMove();

        // Alternate between two adjacent question squares, then leave the pair.
        for (int answer = 1; answer <= 21; answer++) {
            s.manager.answerQuestion(s.displayedIndex(answer % 2 == 1));
            assertEquals(QUESTION + answer % 2, s.piece.getPathIndex());
            assertEquals(TurnStatus.AWAITING_ANSWER, s.game.getTurnStatus(), "Landing after answer " + answer);
            assertSame(s.red, s.game.getCurrentPlayer());
        }
        s.manager.answerQuestion(s.displayedIndex(true));
        assertEquals(QUESTION + 2, s.piece.getPathIndex());
        assertNull(s.manager.getPendingQuestion());
        assertSame(s.green, s.game.getCurrentPlayer());
    }

    // ----- FR-QST-04: a question movement can land on another question square -----

    @Test
    void answerOntoAnotherQuestionSquareAsksAgainInTheSameTurn() {
        Setup s = new Setup(Difficulty.MEDIUM, bank(Difficulty.values()), 2);
        s.makeQuestion(QUESTION + 2, Difficulty.EASY);
        s.rollAndMove();

        s.manager.answerQuestion(s.displayedIndex(true));

        assertEquals(TurnStatus.AWAITING_ANSWER, s.game.getTurnStatus());
        assertEquals(Difficulty.EASY, s.manager.getPendingQuestion().getLevel());
        assertSame(s.red, s.game.getCurrentPlayer());
    }

    // ----- FR-CAP-07 / FR-QST-04: only an actual landing triggers another question -----

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    void blockedAnswerActivatesOnlyTheSquareActuallyReached(int blockDistance) {
        Setup s = new Setup(Difficulty.HARD, bank(Difficulty.values()), 2);
        s.makeQuestion(QUESTION + 1, Difficulty.EASY);
        for (Piece blocker : s.green.getPieces().subList(0, 2)) {
            s.placeOnRedIndex(blocker, PlayerColor.GREEN, QUESTION + blockDistance);
        }

        s.rollAndMove();
        s.manager.answerQuestion(s.displayedIndex(true));

        assertEquals(QUESTION + blockDistance - 1, s.piece.getPathIndex());
        String expected = blockDistance == 1 ? "cannot move forward and stays." : "moves forward 1 square.";
        assertTrue(s.manager.pollNotices().stream().anyMatch(n -> n.endsWith(expected)));
        if (blockDistance == 1) {
            assertNull(s.manager.getPendingQuestion());
            assertEquals(TurnStatus.AWAITING_ROLL, s.game.getTurnStatus());
            assertSame(s.green, s.game.getCurrentPlayer());
        } else {
            assertEquals(TurnStatus.AWAITING_ANSWER, s.game.getTurnStatus());
            assertEquals(Difficulty.EASY, s.manager.getPendingQuestion().getLevel());
            assertSame(s.red, s.game.getCurrentPlayer());
        }
    }

    @Test
    void wrongAnswerReportsOnlyTheDistanceBackToStart() {
        Setup s = new Setup(Difficulty.HARD, bank(Difficulty.values()), 0);
        s.piece.moveTo(0);
        s.makeQuestion(1, Difficulty.HARD);
        s.rollAndMove();

        s.manager.answerQuestion(s.displayedIndex(false));

        assertEquals(0, s.piece.getPathIndex());
        assertTrue(s.manager.pollNotices().stream().anyMatch(n -> n.endsWith("moves back 1 square.")));
    }

    @Test
    void overshootingHomeReportsNoMovement() {
        Setup s = new Setup(Difficulty.HARD, bank(Difficulty.values()), 0);
        int penultimate = s.board.getRoute(PlayerColor.RED).size() - 2;
        // Synthetic landing to exercise the notice. Generated boards exclude home questions.
        s.makeQuestion(penultimate, Difficulty.HARD);
        s.piece.moveTo(penultimate - 1);
        s.rollAndMove();

        s.manager.answerQuestion(s.displayedIndex(true));

        assertEquals(penultimate, s.piece.getPathIndex());
        assertTrue(s.manager.pollNotices().stream().anyMatch(n -> n.endsWith("cannot move forward and stays.")));
    }

    // ----- FR-QST-06: a level without questions is skipped with a notice -----

    @Test
    void levelWithoutQuestionsIsSkippedWithANotice() {
        Setup s = new Setup(Difficulty.HARD, bank(Difficulty.EASY, Difficulty.MEDIUM), 2);

        s.rollAndMove();

        assertNotEquals(TurnStatus.AWAITING_ANSWER, s.game.getTurnStatus());
        assertEquals(QUESTION, s.piece.getPathIndex(), "the piece stays where it landed");
        assertSame(s.green, s.game.getCurrentPlayer(), "the turn continues normally");
        assertTrue(s.manager.pollNotices().stream().anyMatch(n -> n.contains("no hard questions")));
    }

    @Test
    void invalidOnlyLevelSkipsQuestionButPreservesCaptureAndExtraRoll() {
        Question invalid = new Question(7, "Invalid key", Difficulty.HARD, List.of("A", "B", "C", "D"), 4);
        Setup s = new Setup(Difficulty.HARD, List.of(invalid), 5);
        s.piece.moveTo(QUESTION - 6);
        Piece victim = s.green.getPieces().get(0);
        s.placeOnRedIndex(victim, PlayerColor.GREEN, QUESTION);

        s.rollAndMove();

        assertTrue(victim.isInCastle());
        assertEquals(QUESTION, s.piece.getPathIndex());
        assertNull(s.manager.getPendingQuestion());
        assertNull(s.manager.getQuestionPlayer());
        assertTrue(s.manager.getDisplayedAnswers().isEmpty());
        assertTrue(s.manager.pollNotices().stream().anyMatch(n -> n.contains("no hard questions")));
        assertSame(s.red, s.game.getCurrentPlayer());
        assertEquals(TurnStatus.AWAITING_ROLL, s.game.getTurnStatus());
    }

    @Test
    void playersShareOneQuestionCycleAcrossTurns() {
        List<Question> questions = List.of(
                new Question(1, "First?", Difficulty.EASY, List.of(RIGHT, "A", "B", "C"), 0),
                new Question(2, "Second?", Difficulty.EASY, List.of("A", "B", "C", RIGHT), 3));
        Setup s = new Setup(Difficulty.EASY, questions, 2, 2);
        int squareId = s.board.getRoute(PlayerColor.RED).get(QUESTION);
        int greenIndex = s.board.getRoute(PlayerColor.GREEN).indexOf(squareId);
        Piece green = s.green.getPieces().get(0);
        green.moveTo(greenIndex - 3);

        s.rollAndMove();
        int firstId = s.manager.getPendingQuestion().getId();
        s.manager.answerQuestion(s.displayedIndex(true));
        assertSame(s.green, s.game.getCurrentPlayer());
        s.manager.rollDice();
        s.manager.executeMove(s.manager.getLegalMoves().stream()
                .filter(move -> move.getPiece() == green).findFirst().orElseThrow());

        assertEquals(greenIndex, green.getPathIndex());
        assertSame(s.green, s.manager.getQuestionPlayer());
        assertNotEquals(firstId, s.manager.getPendingQuestion().getId());
    }

    // ----- FR-QST-05: bank changes apply from the next game -----

    @Test
    void bankChangesApplyFromTheNextGame() {
        List<Question> bank = new ArrayList<>(bank(Difficulty.values()));
        Setup s = new Setup(Difficulty.MEDIUM, bank, 2);
        bank.clear();

        s.rollAndMove();
        assertEquals(TurnStatus.AWAITING_ANSWER, s.game.getTurnStatus(), "running game keeps its questions");

        Game next = s.manager.startGame(s.settings);
        assertNull(s.manager.getQuestionPlayer());
        assertTrue(s.manager.getDisplayedAnswers().isEmpty());
        assertFalse(next.getQuestionDeck().hasQuestions(Difficulty.MEDIUM), "the next game uses the new bank");
    }

    // ----- FR-QST-02 / NFR-SEC-03: answers are shown in random order -----

    @Test
    void correctAnswerIsNotAlwaysInTheSamePlace() {
        Set<Integer> positions = new HashSet<>();
        for (int trial = 0; trial < 40; trial++) {
            Setup s = new Setup(Difficulty.MEDIUM, bank(Difficulty.values()), 2);
            s.rollAndMove();
            positions.add(s.displayedIndex(true));
        }
        assertTrue(positions.size() > 1, "the correct answer was always shown in the same place");
    }

    // ----- Observer: the View is told about the answer's movement -----

    @Test
    void answerPublishesAPieceMovedEvent() {
        Setup s = new Setup(Difficulty.MEDIUM, bank(Difficulty.values()), 2);
        s.rollAndMove();
        List<GameEvent> events = new ArrayList<>();
        s.manager.addListener(events::add);

        s.manager.answerQuestion(s.displayedIndex(true));

        assertTrue(events.stream().anyMatch(e -> e.type() == GameEvent.Type.PIECE_MOVED && e.piece() == s.piece));
    }

    // ----- helpers -----

    private static final class Setup {
        final GameManager manager;
        final GameSetting settings;
        final Game game;
        final Board board;
        final Player red;
        final Player green;
        final Piece piece;

        /**
         * @param level level of the question square at index 23
         * @param bank  the question bank of the game
         * @param dice  scripted die values in order (face = value + 1)
         */
        Setup(Difficulty level, List<Question> bank, int... dice) {
            this(level, bank, new GameRulesConfig(new Random(0)), dice);
        }

        Setup(Difficulty level, List<Question> bank, GameRulesConfig rules, int... dice) {
            manager = new GameManager(scripted(dice), rules, () -> bank);
            Map<PlayerColor, String> names = new LinkedHashMap<>();
            names.put(PlayerColor.RED, "red");
            names.put(PlayerColor.GREEN, "green");
            settings = new GameSetting(Difficulty.EASY, names);
            game = manager.startGame(settings);
            board = game.getBoard();
            red = game.getPlayers().get(0);
            green = game.getPlayers().get(1);
            piece = red.getPieces().get(0);
            piece.moveTo(START);
            makeQuestion(QUESTION, level);
        }

        /** Rolls and moves red's piece 1 (the only piece that can move on a roll other than 6). */
        void rollAndMove() {
            manager.rollDice();
            manager.executeMove(manager.getLegalMoves().stream()
                    .filter(move -> move.getPiece() == piece)
                    .findFirst().orElseThrow());
        }

        /** Index in the displayed answers of the correct answer, or of a wrong one. */
        int displayedIndex(boolean correct) {
            List<String> shown = manager.getDisplayedAnswers();
            for (int index = 0; index < shown.size(); index++) {
                if (shown.get(index).equals(RIGHT) == correct) {
                    return index;
                }
            }
            throw new AssertionError("answer not displayed");
        }

        void placeOnRedIndex(Piece moving, PlayerColor owner, int redIndex) {
            int squareId = board.getRoute(PlayerColor.RED).get(redIndex);
            moving.moveTo(board.getRoute(owner).indexOf(squareId));
        }

        void makeQuestion(int redIndex, Difficulty level) {
            Square square = board.getSquareAt(PlayerColor.RED, redIndex);
            board.replaceSquare(new QuestionSquare(square.getId(), square.getRow(), square.getColumn(), level));
        }
    }

    /** One question per given level; the correct answer is always the text "right". */
    private static List<Question> bank(Difficulty... levels) {
        List<Question> questions = new ArrayList<>();
        int id = 1;
        for (Difficulty level : levels) {
            questions.add(new Question(id++, level + " question?", level,
                    List.of("wrong 1", RIGHT, "wrong 2", "wrong 3"), 1));
        }
        return questions;
    }

    /** Random whose nextInt(bound) returns the given values in order (die face = value + 1). */
    private static Random scripted(int... values) {
        Deque<Integer> queue = new ArrayDeque<>();
        for (int value : values) {
            queue.add(value);
        }
        return new Random() {
            @Override
            public int nextInt(int bound) {
                Integer next = queue.poll();
                if (next == null || next >= bound) {
                    throw new AssertionError("unexpected roll (bound " + bound + ")");
                }
                return next;
            }
        };
    }
}
