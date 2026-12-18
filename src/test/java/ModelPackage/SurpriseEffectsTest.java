package ModelPackage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Every surprise effect of Table 4 applied through {@link GameManager} (SRS FR-SUR-01 to FR-SUR-04,
 * FR-QST-04). The surprise drawn is fixed by a test rule set and the dice by a scripted random
 * source. Red's piece stands on red route index 20 and a roll of S = 3 brings it onto a surprise
 * square at index 23.
 */
class SurpriseEffectsTest {

    private static final int START = 20;
    private static final int SURPRISE = 23;

    // ----- direct home -----

    @Test
    void directHomeSendsThePieceToItsFinalSquare() {
        Setup s = new Setup(rules(SurpriseType.DIRECT_HOME), 2, 2);

        s.rollAndMove();

        assertTrue(s.piece.isFinished(s.board, PlayerColor.RED));
        assertSame(s.green, s.game.getCurrentPlayer(), "S = 3: the turn passes");
        assertEquals(SurpriseType.DIRECT_HOME, s.manager.getLastSurprise());
    }

    @Test
    void directHomeSurpriseBypassesBlockWithoutCapturingAlongTheRoute() {
        Setup s = new Setup(rules(SurpriseType.DIRECT_HOME), 2, 2);
        Piece opponent = s.green.getPieces().get(0);
        s.makeRegular(SURPRISE + 2);
        s.placeOnRedIndex(opponent, PlayerColor.GREEN, SURPRISE + 2);
        for (Piece blocker : s.green.getPieces().subList(1, 3)) {
            s.placeOnRedIndex(blocker, PlayerColor.GREEN, SURPRISE + 1);
        }
        List<Integer> before = s.green.getPieces().stream().map(Piece::getPathIndex).toList();

        s.rollAndMove();

        assertTrue(s.piece.isFinished(s.board, PlayerColor.RED));
        assertEquals(before, s.green.getPieces().stream().map(Piece::getPathIndex).toList());
        assertEquals(SurpriseType.DIRECT_HOME, s.manager.pollSurprise());
        assertNull(s.manager.pollSurprise());
    }

    @Test
    void directHomeOfTheLastPieceFinishesThePlayer() {
        Setup s = new Setup(rules(SurpriseType.DIRECT_HOME), 2, 2);
        int finalIndex = s.board.getRoute(PlayerColor.RED).size() - 1;
        for (Piece other : s.red.getPieces()) {
            if (other != s.piece) {
                other.moveTo(finalIndex);
            }
        }

        s.rollAndMove();

        assertEquals(List.of(s.red, s.green), s.game.getFinishingOrder());
        assertEquals(GameStatus.FINISHED, s.game.getStatus(), "two players: the game ends");
    }

    // ----- return to castle -----

    @Test
    void returnToCastleSendsThePieceBack() {
        Setup s = new Setup(rules(SurpriseType.RETURN_CASTLE), 2, 2);

        s.rollAndMove();

        assertTrue(s.piece.isInCastle());
        assertSame(s.green, s.game.getCurrentPlayer());
    }

    // ----- three squares back -----

    @Test
    void backThreeMovesThePieceBackAndCaptures() {
        Setup s = new Setup(rules(SurpriseType.BACK_THREE), 2, 2);
        s.makeRegular(START);
        Piece victim = s.green.getPieces().get(0);
        s.placeOnRedIndex(victim, PlayerColor.GREEN, START);

        s.rollAndMove();

        assertEquals(START, s.piece.getPathIndex());
        assertTrue(victim.isInCastle(), "FR-CAP-01: surprise movement captures");
        assertSame(s.green, s.game.getCurrentPlayer());
    }

    @Test
    void backThreeOntoAnotherSurpriseSquareActivatesItInTheSameTurn() {
        Setup s = new Setup(rules(SurpriseType.BACK_THREE, SurpriseType.RETURN_CASTLE), 2, 2);
        s.makeSurprise(START);

        s.rollAndMove();

        assertTrue(s.manager.pollNotices().stream().anyMatch(n -> n.endsWith("moves back 3 squares.")));
        assertTrue(s.piece.isInCastle(), "FR-QST-04: the second surprise square was activated");
        assertEquals(SurpriseType.BACK_THREE, s.manager.pollSurprise());
        assertEquals(SurpriseType.RETURN_CASTLE, s.manager.pollSurprise());
        assertNull(s.manager.pollSurprise());
        assertEquals(SurpriseType.RETURN_CASTLE, s.manager.getLastSurprise());
        assertSame(s.green, s.game.getCurrentPlayer());
    }

    @Test
    void occupiedSurpriseProtectsResidentWhileApplyingEffectToMover() {
        Setup s = new Setup(rules(SurpriseType.RETURN_CASTLE), 2, 2);
        Piece resident = s.green.getPieces().get(0);
        s.placeOnRedIndex(resident, PlayerColor.GREEN, SURPRISE);
        int original = resident.getPathIndex();
        assertTrue(original >= 0);

        s.rollAndMove();

        assertEquals(original, resident.getPathIndex());
        assertTrue(s.piece.isInCastle());
        assertEquals(SurpriseType.RETURN_CASTLE, s.manager.pollSurprise());
        assertNull(s.manager.pollSurprise());
    }

    @Test
    void chainedSurpriseProtectsResidentAndStillActivatesOnBackwardLanding() {
        Setup s = new Setup(rules(SurpriseType.BACK_THREE, SurpriseType.DIRECT_HOME), 2, 2);
        s.makeSurprise(START);
        Piece resident = s.green.getPieces().get(0);
        s.placeOnRedIndex(resident, PlayerColor.GREEN, START);
        int original = resident.getPathIndex();
        assertTrue(original >= 0);

        s.rollAndMove();

        assertEquals(original, resident.getPathIndex());
        assertTrue(s.piece.isFinished(s.board, PlayerColor.RED));
        assertEquals(SurpriseType.BACK_THREE, s.manager.pollSurprise());
        assertEquals(SurpriseType.DIRECT_HOME, s.manager.pollSurprise());
        assertNull(s.manager.pollSurprise());
    }

    // ----- lose next turn -----

    @Test
    void loseNextTurnSkipsThePlayerOnce() {
        // red S = 3; green S = 1 and yellow S = 1 cannot move; red is skipped; green S = 1.
        Setup s = new Setup(rules(SurpriseType.LOSE_NEXT_TURN), 3, 2, 0, 0);

        s.rollAndMove();
        assertSame(s.green, s.game.getCurrentPlayer());
        assertTrue(s.red.isSkippingNextTurn());

        s.manager.rollDice();
        assertSame(s.yellow, s.game.getCurrentPlayer());
        s.manager.rollDice();

        assertSame(s.green, s.game.getCurrentPlayer(), "FR-SUR-04: red loses this turn");
        assertFalse(s.red.isSkippingNextTurn(), "the lost turn is used up");
    }

    @Test
    void loseNextTurnCancelsAPendingExtraRoll() {
        Setup s = new Setup(rules(SurpriseType.LOSE_NEXT_TURN), 2, 5);
        s.piece.moveTo(SURPRISE - 6);

        s.manager.rollDice();
        s.manager.executeMove(s.moveOf(s.piece));

        assertSame(s.green, s.game.getCurrentPlayer(), "FR-SUR-04: no extra roll after S = 6");
    }

    // ----- extra roll -----

    @Test
    void extraRollUsesTheStepsAndUltraBoostDice() {
        // red S = 3 onto the surprise; extra roll S = 1, N = 4 (Easy game: still UltraBoost).
        Setup s = new Setup(rules(SurpriseType.EXTRA_ROLL), 2, 2, 0, 3);

        s.rollAndMove();
        assertSame(s.red, s.game.getCurrentPlayer());
        assertEquals(TurnStatus.AWAITING_ROLL, s.game.getTurnStatus());
        assertTrue(s.game.isSurpriseRollDue());

        DiceRoll extra = s.manager.rollDice();

        assertEquals(RollType.SURPRISE_EXTRA, extra.getRollType());
        assertEquals(1, extra.getStepsResult());
        assertEquals(4, extra.getSpecialResult());
        assertEquals(3, extra.getMovementValue(), "M = S x (N - 1)");
        assertFalse(s.game.isSurpriseRollDue());
        s.manager.executeMove(s.moveOf(s.piece));
        assertEquals(SURPRISE + 3, s.piece.getPathIndex());
        assertSame(s.green, s.game.getCurrentPlayer());
    }

    @Test
    void sixOfTheExtraRollGivesAnotherRollButIsNotCountedAsASix() {
        // 1st roll S = 6 (six #1) onto the surprise; extra roll S = 6, N = 1 (not counted);
        // 2nd normal S = 6 is only six #2, so it can be used; 3rd normal S = 6 is cancelled.
        Setup s = new Setup(rules(SurpriseType.EXTRA_ROLL), 2, 5, 5, 0, 5, 5);
        s.piece.moveTo(SURPRISE - 6);

        s.manager.rollDice();
        s.manager.executeMove(s.moveOf(s.piece));
        DiceRoll extra = s.manager.rollDice();
        assertEquals(RollType.SURPRISE_EXTRA, extra.getRollType());
        s.manager.executeMove(s.castleExit());
        assertSame(s.red, s.game.getCurrentPlayer(), "a 6 on the extra roll gives another roll");

        s.manager.rollDice();
        assertEquals(TurnStatus.AWAITING_MOVE, s.game.getTurnStatus(), "only the second counted six");
        s.manager.executeMove(s.castleExit());
        s.manager.rollDice();

        assertSame(s.green, s.game.getCurrentPlayer(), "the third counted six is cancelled (FR-TRN-06)");
    }

    @ParameterizedTest
    @EnumSource(value = Difficulty.class, names = {"MEDIUM", "HARD"})
    void surpriseUsesUltraBoostAndAllowsADifferentPieceToMove(Difficulty difficulty) {
        // Normal S=3, N=2, then surprise S=1, N=6 (outside the Medium Boost range).
        Setup s = new Setup(difficulty, rules(SurpriseType.EXTRA_ROLL), 2, 2, 1, 0, 5);
        Piece other = s.red.getPieces().get(1);
        other.moveTo(10);
        s.makeRegular(15);
        s.rollAndMove();

        DiceRoll extra = s.manager.rollDice();
        assertEquals(RollType.SURPRISE_EXTRA, extra.getRollType());
        assertEquals(6, extra.getSpecialResult());
        assertEquals(5, extra.getMovementValue());
        s.manager.executeMove(s.moveOf(other));

        assertEquals(15, other.getPathIndex());
        assertEquals(SURPRISE, s.piece.getPathIndex());
        assertSame(s.green, s.game.getCurrentPlayer());
    }

    @Test
    void nonSixSurpriseDoesNotResetTwoNormalSixesOrConsumeTheEarnedRoll() {
        Setup s = new Setup(rules(SurpriseType.EXTRA_ROLL), 2, 5, 5, 1, 1, 5);
        s.piece.moveTo(SURPRISE - 12);
        s.makeRegular(SURPRISE - 6);
        s.makeRegular(SURPRISE + 2);
        s.rollAndMove();
        s.rollAndMove();

        DiceRoll extra = s.manager.rollDice();
        assertEquals(RollType.SURPRISE_EXTRA, extra.getRollType());
        assertEquals(2, extra.getStepsResult());
        s.manager.executeMove(s.moveOf(s.piece));
        assertSame(s.red, s.game.getCurrentPlayer());

        DiceRoll third = s.manager.rollDice();
        assertEquals(RollType.NORMAL, third.getRollType());
        assertTrue(third.isSix());
        assertNull(s.game.getCurrentRoll());
        assertEquals(SURPRISE + 2, s.piece.getPathIndex());
        assertSame(s.green, s.game.getCurrentPlayer());
    }

    @Test
    void surpriseSixAloneEarnsAnotherRollEvenWithoutALegalMove() {
        Setup s = new Setup(rules(SurpriseType.EXTRA_ROLL), 2, 2, 5, 0, 0);
        s.rollAndMove();
        for (Piece piece : s.red.getPieces().subList(1, 4)) {
            piece.moveTo(10);
        }
        DiceRoll extra = s.manager.rollDice();

        assertEquals(RollType.SURPRISE_EXTRA, extra.getRollType());
        assertTrue(extra.isSix());
        assertEquals(0, extra.getMovementValue());
        assertTrue(s.manager.getLegalMoves().isEmpty());
        assertSame(s.red, s.game.getCurrentPlayer());
        assertEquals(TurnStatus.AWAITING_ROLL, s.game.getTurnStatus());
        assertEquals(RollType.NORMAL, s.manager.rollDice().getRollType());
    }

    @Test
    void loseNextTurnOnSurpriseSixCancelsItsBonusAndSkipsExactlyOnce() {
        Setup s = new Setup(rules(SurpriseType.EXTRA_ROLL, SurpriseType.LOSE_NEXT_TURN), 2, 2, 5, 1, 0, 0);
        s.makeSurprise(SURPRISE + 6);
        s.rollAndMove();
        s.rollAndMove();

        assertSame(s.green, s.game.getCurrentPlayer());
        assertTrue(s.red.isSkippingNextTurn());
        s.manager.rollDice();
        assertSame(s.green, s.game.getCurrentPlayer());
        assertFalse(s.red.isSkippingNextTurn());
        s.manager.rollDice();
        assertSame(s.red, s.game.getCurrentPlayer());
    }

    // ----- opponent setback -----

    @Test
    void opponentSetbackWaitsForATargetThenMovesItBackHalfTheStepsRoundedUp() {
        // red S = 3 onto the surprise; setback die S = 5 -> 3 squares back.
        Setup s = new Setup(rules(SurpriseType.OPPONENT_BACK), 2, 2, 4);
        Piece target = s.green.getPieces().get(0);
        s.placeOnRedIndex(target, PlayerColor.GREEN, 35);
        int before = target.getPathIndex();

        s.rollAndMove();

        assertEquals(TurnStatus.AWAITING_TARGET, s.game.getTurnStatus());
        assertEquals(List.of(target), s.manager.getSurpriseTargets());
        assertSame(s.green, s.game.getOwner(target));

        s.manager.chooseSurpriseTarget(target);

        assertEquals(before - 3, target.getPathIndex(), "ceil(5 / 2) = 3");
        assertTrue(s.manager.getSurpriseTargets().isEmpty());
        assertSame(s.green, s.game.getCurrentPlayer());
        assertEquals(TurnStatus.AWAITING_ROLL, s.game.getTurnStatus());
    }

    @Test
    void setbackKeepsTheDieValueSeparateFromTheDistanceBeforeABlock() {
        Setup s = new Setup(rules(SurpriseType.OPPONENT_BACK), 2, 2, 4);
        Piece target = s.green.getPieces().get(0);
        s.placeOnRedIndex(target, PlayerColor.GREEN, 35);
        s.makeRegular(34);
        s.red.getPieces().get(1).moveTo(33);
        s.red.getPieces().get(2).moveTo(33);
        int before = target.getPathIndex();

        s.rollAndMove();
        s.manager.chooseSurpriseTarget(target);

        assertEquals(before - 1, target.getPathIndex());
        assertTrue(s.manager.pollNotices().stream().anyMatch(n ->
                n.startsWith("Setback die: 5.") && n.endsWith("moves back 1 square.")));
    }

    @Test
    void backThreeReportsTwoSquaresWhenItReachesStart() {
        Setup s = new Setup(rules(SurpriseType.BACK_THREE), 2, 0);
        s.piece.moveTo(1);
        s.makeSurprise(2);

        s.rollAndMove();

        assertEquals(0, s.piece.getPathIndex());
        assertTrue(s.manager.pollNotices().stream().anyMatch(n -> n.endsWith("moves back 2 squares.")));
    }

    @Test
    void opponentSetbackActivatesAQuestionOnTheTargetsRoute() {
        Setup s = setupSetbackQuestion();
        Piece target = s.green.getPieces().get(0);
        s.rollAndMove();
        assertNull(s.manager.getQuestionPlayer());
        s.manager.chooseSurpriseTarget(target);

        assertEquals(TurnStatus.AWAITING_ANSWER, s.game.getTurnStatus());
        assertEquals(Difficulty.EASY, s.manager.getPendingQuestion().getLevel());
        assertSame(s.red, s.game.getCurrentPlayer());
        assertSame(s.green, s.manager.getQuestionPlayer());
        assertTrue(s.manager.getSurpriseTargets().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void setbackAnswerMovesAndCapturesOnTheGreenRoute(boolean correct) {
        Setup s = setupSetbackQuestion();
        Piece target = s.green.getPieces().get(0);
        Piece victim = s.red.getPieces().get(1);
        int destination = correct ? 35 : 33;
        s.makeRegular(destination);
        victim.moveTo(destination);

        s.rollAndMove();
        s.manager.chooseSurpriseTarget(target);
        s.manager.pollNotices();
        int answer = s.manager.getDisplayedAnswers().indexOf(correct ? "2" : "1");
        assertEquals(correct, s.manager.answerQuestion(answer));

        assertTrue(victim.isInCastle(), "Green must capture the red piece on the answer destination");
        assertSame(s.board.getSquareAt(PlayerColor.RED, destination),
                target.getCurrentSquare(s.board, PlayerColor.GREEN));
        assertEquals(SURPRISE, s.piece.getPathIndex());
        assertTrue(s.manager.pollNotices().stream().anyMatch(n -> n.contains("green's piece 1")));
    }

    @Test
    void blockedWrongAnswerAfterSetbackKeepsCaptureWithoutRepeatingQuestion() {
        Setup s = setupSetbackQuestion();
        Piece target = s.green.getPieces().get(0);
        Piece victim = s.red.getPieces().get(1);
        victim.moveTo(34);
        s.red.getPieces().get(2).moveTo(33);
        s.red.getPieces().get(3).moveTo(33);

        s.rollAndMove();
        s.manager.chooseSurpriseTarget(target);
        assertTrue(victim.isInCastle());
        assertEquals(TurnStatus.AWAITING_ANSWER, s.game.getTurnStatus());
        assertFalse(s.manager.answerQuestion(s.manager.getDisplayedAnswers().indexOf("1")));

        assertTrue(victim.isInCastle());
        assertSame(s.board.getSquareAt(PlayerColor.RED, 34), target.getCurrentSquare(s.board, PlayerColor.GREEN));
        assertNull(s.manager.getPendingQuestion());
        assertEquals(TurnStatus.AWAITING_ROLL, s.game.getTurnStatus());
        assertSame(s.green, s.game.getCurrentPlayer());
    }

    @Test
    void answerTriggersAnotherSurpriseAndQuestionBeforeTheTurnPasses() {
        Setup s = setupSetbackQuestion(rules(SurpriseType.OPPONENT_BACK, SurpriseType.BACK_THREE));
        Piece target = s.green.getPieces().get(0);
        s.makeSurprise(35);
        Square second = s.board.getSquareAt(PlayerColor.RED, 32);
        s.board.replaceSquare(new QuestionSquare(second.getId(), second.getRow(), second.getColumn(), Difficulty.EASY));
        s.makeRegular(33);

        // Setback to 34, correct answer to 35, then back three to the second question.
        s.rollAndMove();
        assertEquals(SurpriseType.OPPONENT_BACK, s.manager.pollSurprise());
        s.manager.chooseSurpriseTarget(target);
        s.manager.answerQuestion(s.manager.getDisplayedAnswers().indexOf("2"));

        assertEquals(SurpriseType.BACK_THREE, s.manager.pollSurprise());
        assertEquals(second.getId(), target.getCurrentSquare(s.board, PlayerColor.GREEN).getId());
        assertEquals(TurnStatus.AWAITING_ANSWER, s.game.getTurnStatus());
        assertSame(s.red, s.game.getCurrentPlayer());
        assertSame(s.green, s.manager.getQuestionPlayer());

        s.manager.answerQuestion(s.manager.getDisplayedAnswers().indexOf("2"));

        assertSame(s.board.getSquareAt(PlayerColor.RED, 33), target.getCurrentSquare(s.board, PlayerColor.GREEN));
        assertEquals(SURPRISE, s.piece.getPathIndex());
        assertNull(s.manager.getPendingQuestion());
        assertNull(s.manager.getQuestionPlayer());
        assertNull(s.manager.pollSurprise());
        assertEquals(TurnStatus.AWAITING_ROLL, s.game.getTurnStatus());
        assertSame(s.green, s.game.getCurrentPlayer());
    }

    private static Setup setupSetbackQuestion() {
        return setupSetbackQuestion(rules(SurpriseType.OPPONENT_BACK));
    }

    private static Setup setupSetbackQuestion(GameRulesConfig rules) {
        // Move back two squares so both answer destinations start clear of the target.
        Setup s = new Setup(rules, 2, 2, 2);
        s.placeOnRedIndex(s.green.getPieces().get(0), PlayerColor.GREEN, 36);
        Square square = s.board.getSquareAt(PlayerColor.RED, 34);
        s.board.replaceSquare(new QuestionSquare(square.getId(), square.getRow(), square.getColumn(), Difficulty.EASY));
        Question question = new Question(1, "Which number is even?", Difficulty.EASY,
                List.of("1", "2", "3", "5"), 1);
        s.game.setQuestionDeck(new QuestionDeck(List.of(question), new Random(0)));
        return s;
    }

    @Test
    void opponentSetbackActivatesASurpriseOnTheMovedPiece() {
        Setup s = new Setup(rules(SurpriseType.OPPONENT_BACK, SurpriseType.RETURN_CASTLE), 2, 2, 0);
        Piece target = s.green.getPieces().get(0);
        s.placeOnRedIndex(target, PlayerColor.GREEN, 35);
        s.makeSurprise(34);

        s.rollAndMove();
        s.manager.chooseSurpriseTarget(target);

        assertTrue(target.isInCastle());
        assertEquals(SURPRISE, s.piece.getPathIndex());
        assertSame(s.green, s.game.getCurrentPlayer());
    }

    @Test
    void blockedBackThreeAfterSetbackDoesNotReactivateTheSurprise() {
        Setup s = new Setup(rules(SurpriseType.OPPONENT_BACK, SurpriseType.BACK_THREE), 2, 2, 0);
        Piece target = s.green.getPieces().get(0);
        s.placeOnRedIndex(target, PlayerColor.GREEN, 35);
        s.makeSurprise(34);
        s.red.getPieces().get(1).moveTo(33);
        s.red.getPieces().get(2).moveTo(33);

        s.rollAndMove();
        s.manager.chooseSurpriseTarget(target);

        List<String> notices = s.manager.pollNotices();
        assertTrue(notices.stream().anyMatch(n -> n.endsWith("moves back 1 square.")));
        assertTrue(notices.stream().anyMatch(n -> n.endsWith("cannot move back and stays.")));
        assertSame(s.board.getSquareAt(PlayerColor.RED, 34), target.getCurrentSquare(s.board, PlayerColor.GREEN));
        assertEquals(SurpriseType.OPPONENT_BACK, s.manager.pollSurprise());
        assertEquals(SurpriseType.BACK_THREE, s.manager.pollSurprise());
        assertNull(s.manager.pollSurprise());
        assertEquals(TurnStatus.AWAITING_ROLL, s.game.getTurnStatus());
        assertSame(s.green, s.game.getCurrentPlayer());
    }

    @ParameterizedTest
    @CsvSource({"2, 6", "3, 3", "3, 6"})
    void chainedDirectHomeRanksTheOpponentAndResolvesTheOriginalTurn(int players, int roll) {
        Setup s = new Setup(rules(SurpriseType.OPPONENT_BACK, SurpriseType.DIRECT_HOME), players, roll - 1, 0);
        s.piece.moveTo(SURPRISE - roll);
        Piece target = s.green.getPieces().get(0);
        int home = s.board.getRoute(PlayerColor.GREEN).size() - 1;
        for (Piece other : s.green.getPieces()) {
            if (other != target) {
                other.moveTo(home);
            }
        }
        s.placeOnRedIndex(target, PlayerColor.GREEN, 35);
        s.makeSurprise(34);

        s.rollAndMove();
        assertSame(s.red, s.game.getCurrentPlayer());
        s.manager.chooseSurpriseTarget(target);

        assertTrue(s.green.hasFinished(s.board));
        if (players == 2) {
            assertEquals(GameStatus.FINISHED, s.game.getStatus());
            assertEquals(List.of(s.green, s.red), s.game.getFinishingOrder());
        } else {
            assertEquals(List.of(s.green), s.game.getFinishingOrder());
            assertSame(roll == 6 ? s.red : s.yellow, s.game.getCurrentPlayer());
            assertEquals(TurnStatus.AWAITING_ROLL, s.game.getTurnStatus());
        }
    }

    @Test
    void consecutiveSetbacksRequestTwoChoicesBeforePassingTheTurn() {
        Setup s = new Setup(rules(SurpriseType.OPPONENT_BACK, SurpriseType.OPPONENT_BACK), 2, 2, 0, 0);
        Piece target = s.green.getPieces().get(0);
        s.placeOnRedIndex(target, PlayerColor.GREEN, 35);
        s.makeSurprise(34);
        s.makeRegular(33);
        int start = target.getPathIndex();

        s.rollAndMove();
        for (int choice = 0; choice < 2; choice++) {
            assertEquals(SurpriseType.OPPONENT_BACK, s.manager.pollSurprise());
            assertSame(s.red, s.game.getCurrentPlayer());
            assertEquals(TurnStatus.AWAITING_TARGET, s.game.getTurnStatus());
            assertEquals(List.of(target), s.manager.getSurpriseTargets());
            s.manager.chooseSurpriseTarget(target);
        }

        assertNull(s.manager.pollSurprise());
        assertEquals(start - 2, target.getPathIndex());
        assertSame(s.green, s.game.getCurrentPlayer());
        assertEquals(TurnStatus.AWAITING_ROLL, s.game.getTurnStatus());
    }

    @Test
    void opponentSetbackCanCaptureOnTheSquareItReaches() {
        // setback die S = 1 -> 1 square back, onto a lone red piece.
        Setup s = new Setup(rules(SurpriseType.OPPONENT_BACK), 2, 2, 0);
        Piece target = s.green.getPieces().get(0);
        Piece redVictim = s.red.getPieces().get(1);
        s.placeOnRedIndex(target, PlayerColor.GREEN, 35);
        s.makeRegular(34);
        redVictim.moveTo(34);

        s.rollAndMove();
        s.manager.chooseSurpriseTarget(target);

        assertTrue(redVictim.isInCastle(), "FR-CAP-01 applies to the moved opponent piece");
    }

    @Test
    void onlyOfferedOpponentPiecesCanBeChosen() {
        Setup s = new Setup(rules(SurpriseType.OPPONENT_BACK), 2, 2);
        Piece target = s.green.getPieces().get(0);
        s.placeOnRedIndex(target, PlayerColor.GREEN, 35);

        s.rollAndMove();

        assertThrows(IllegalArgumentException.class,
                () -> s.manager.chooseSurpriseTarget(s.green.getPieces().get(1)), "a piece in the castle");
        assertThrows(IllegalArgumentException.class,
                () -> s.manager.chooseSurpriseTarget(s.red.getPieces().get(1)), "the player's own piece");
        assertThrows(IllegalStateException.class, s.manager::rollDice, "the turn waits for the target");
    }

    @Test
    void opponentSetbackIsCancelledWhenNoOpponentPieceCanMoveBack() {
        Setup s = new Setup(rules(SurpriseType.OPPONENT_BACK), 2, 2);

        s.rollAndMove();

        assertSame(s.green, s.game.getCurrentPlayer(), "FR-SUR-02: the effect is cancelled");
        assertEquals(TurnStatus.AWAITING_ROLL, s.game.getTurnStatus());
        assertTrue(s.manager.pollNotices().stream().anyMatch(notice -> notice.contains("cancelled")));
        assertTrue(s.manager.pollNotices().isEmpty(), "notices are cleared once read");
    }

    // ----- helpers -----

    /** An Easy game of red and green (and yellow) with red's piece 1 on index 20 and a surprise square on 23. */
    private static final class Setup {
        final GameManager manager;
        final Game game;
        final Board board;
        final Player red;
        final Player green;
        final Player yellow;
        final Piece piece;

        /**
         * @param rules       surprise draws
         * @param playerCount 2 (red, green) or 3 (red, green, yellow)
         * @param dice        scripted die values in order (face = value + 1)
         */
        Setup(GameRulesConfig rules, int playerCount, int... dice) {
            this(Difficulty.EASY, rules, playerCount, dice);
        }

        Setup(Difficulty difficulty, GameRulesConfig rules, int playerCount, int... dice) {
            manager = new GameManager(scripted(dice), rules);
            Map<PlayerColor, String> names = new LinkedHashMap<>();
            names.put(PlayerColor.RED, "red");
            names.put(PlayerColor.GREEN, "green");
            if (playerCount == 3) {
                names.put(PlayerColor.YELLOW, "yellow");
            }
            game = manager.startGame(new GameSetting(difficulty, names));
            board = game.getBoard();
            red = game.getPlayers().get(0);
            green = game.getPlayers().get(1);
            yellow = playerCount == 3 ? game.getPlayers().get(2) : null;
            piece = red.getPieces().get(0);
            piece.moveTo(START);
            makeSurprise(SURPRISE);
        }

        /** Rolls and moves red's piece 1 (the only piece that can move on a roll other than 6). */
        void rollAndMove() {
            manager.rollDice();
            manager.executeMove(moveOf(piece));
        }

        Move moveOf(Piece moving) {
            return manager.getLegalMoves().stream()
                    .filter(move -> move.getPiece() == moving)
                    .findFirst().orElseThrow();
        }

        Move castleExit() {
            return manager.getLegalMoves().stream()
                    .filter(Move::isCastleExit)
                    .findFirst().orElseThrow();
        }

        void placeOnRedIndex(Piece moving, PlayerColor owner, int redIndex) {
            int squareId = board.getRoute(PlayerColor.RED).get(redIndex);
            moving.moveTo(board.getRoute(owner).indexOf(squareId));
        }

        void makeSurprise(int redIndex) {
            Square square = board.getSquareAt(PlayerColor.RED, redIndex);
            board.replaceSquare(new SurpriseSquare(square.getId(), square.getRow(), square.getColumn()));
        }

        void makeRegular(int redIndex) {
            Square square = board.getSquareAt(PlayerColor.RED, redIndex);
            board.replaceSquare(new RegularSquare(square.getId(), square.getRow(), square.getColumn()));
        }
    }

    /** Rule set whose surprise draws return the given effects in order. */
    private static GameRulesConfig rules(SurpriseType... draws) {
        Deque<SurpriseType> queue = new ArrayDeque<>(Arrays.asList(draws));
        return new GameRulesConfig(new Random(0)) {
            @Override
            public SurpriseType drawSurprise() {
                SurpriseType next = queue.poll();
                if (next == null) {
                    throw new AssertionError("unexpected surprise draw");
                }
                return next;
            }
        };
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
