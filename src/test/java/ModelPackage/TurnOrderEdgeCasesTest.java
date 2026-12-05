package ModelPackage;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Turn order with surprises (SRS FR-TRN-01, FR-TRN-06, FR-SUR-03, FR-SUR-04, FR-END-01): the
 * three-sixes count after a surprise extra roll, two lost turns in a row, and a player who
 * finishes while every other player has a lost turn. Dice and surprises are scripted.
 */
class TurnOrderEdgeCasesTest {

    private static final int START = 20;
    private static final int SURPRISE = 23;

    /**
     * Normal 6, normal 6, normal 3 onto an extra-roll surprise, surprise roll 6, normal 6. The 3
     * ended the run of sixes and the surprise roll is not counted, so the last 6 is the first of
     * a new run and is not cancelled (FR-TRN-06, FR-SUR-03).
     */
    @Test
    void aNormalRollOtherThanSixEndsTheRunOfSixes() {
        Setup s = new Setup(rules(SurpriseType.EXTRA_ROLL),
                5,      // normal 6
                5,      // normal 6
                2,      // normal 3
                5, 0,   // surprise roll: S = 6, N = 1
                5);     // normal 6
        s.manager.rollDice();
        s.manager.executeMove(s.castleExit());
        s.manager.rollDice();
        s.manager.executeMove(s.castleExit());
        assertEquals(3, s.manager.rollDice().getStepsResult());
        s.manager.executeMove(s.moveOf(s.piece));                 // onto the surprise: extra roll
        assertTrue(s.game.isSurpriseRollDue());
        assertEquals(RollType.SURPRISE_EXTRA, s.manager.rollDice().getRollType());
        s.manager.executeMove(s.castleExit());                    // its 6 grants another roll
        assertSame(s.red, s.game.getCurrentPlayer());

        DiceRoll last = s.manager.rollDice();

        assertEquals(6, last.getStepsResult());
        assertSame(s.red, s.game.getCurrentPlayer(), "the 6 after the 3 is not a third six in a row");
        assertEquals(TurnStatus.AWAITING_MOVE, s.game.getTurnStatus());
    }

    /**
     * Two players: red loses its next turn, then green loses its next turn. Each loses exactly one
     * turn, so after green's move it is red's turn (FR-SUR-04).
     */
    @Test
    void whenBothPlayersLoseTheirNextTurnEachLosesOneTurn() {
        Setup s = new Setup(rules(SurpriseType.LOSE_NEXT_TURN, SurpriseType.LOSE_NEXT_TURN),
                2,   // red 3: onto the surprise
                2);  // green 3: onto a surprise
        Piece greenPiece = s.green.getPieces().get(0);
        int greenFrom = freeGreenIndex(s);
        greenPiece.moveTo(greenFrom);
        Square square = s.board.getSquareAt(PlayerColor.GREEN, greenFrom + 3);
        s.board.replaceSquare(new SurpriseSquare(square.getId(), square.getRow(), square.getColumn()));

        s.manager.rollDice();
        s.manager.executeMove(s.moveOf(s.piece));                 // red: lose next turn
        assertSame(s.green, s.game.getCurrentPlayer());
        s.manager.rollDice();
        s.manager.executeMove(s.moveOf(greenPiece));              // green: lose next turn

        assertSame(s.red, s.game.getCurrentPlayer());
        assertEquals(TurnStatus.AWAITING_ROLL, s.game.getTurnStatus());
        assertTrue(!s.red.isSkippingNextTurn() && !s.green.isSkippingNextTurn(),
                "both lost turns are used up");
    }

    /**
     * Three players: green and yellow each lose their next turn, then red brings its last piece
     * home. Red is excluded from later turns, so the turn goes to green (FR-END-01, FR-TRN-01).
     */
    @Test
    void aPlayerWhoFinishesNeverStaysTheCurrentPlayer() {
        GameManager manager = new GameManager(scripted(0, 2, 2, 0),
                rules(SurpriseType.LOSE_NEXT_TURN, SurpriseType.LOSE_NEXT_TURN), List::of);
        Map<PlayerColor, String> names = new LinkedHashMap<>();
        names.put(PlayerColor.RED, "red");
        names.put(PlayerColor.GREEN, "green");
        names.put(PlayerColor.YELLOW, "yellow");
        Game game = manager.startGame(new GameSetting(Difficulty.EASY, names));
        Board board = game.getBoard();
        Player red = game.getPlayers().get(0);
        Player green = game.getPlayers().get(1);
        Player yellow = game.getPlayers().get(2);
        int home = board.getRoute(PlayerColor.RED).size() - 1;
        for (int i = 0; i < 3; i++) {
            red.getPieces().get(i).moveTo(home);
        }
        Piece lastRed = red.getPieces().get(3);
        lastRed.moveTo(home - 2);
        Piece greenPiece = green.getPieces().get(0);
        Piece yellowPiece = yellow.getPieces().get(0);
        greenPiece.moveTo(START);
        yellowPiece.moveTo(START);
        for (PlayerColor color : List.of(PlayerColor.GREEN, PlayerColor.YELLOW)) {
            Square square = board.getSquareAt(color, SURPRISE);
            board.replaceSquare(new SurpriseSquare(square.getId(), square.getRow(), square.getColumn()));
        }

        manager.rollDice();                                       // red 1
        manager.executeMove(manager.getLegalMoves().get(0));
        manager.rollDice();                                       // green 3: lose next turn
        manager.executeMove(moveOf(manager, greenPiece));
        manager.rollDice();                                       // yellow 3: lose next turn
        manager.executeMove(moveOf(manager, yellowPiece));
        assertSame(red, game.getCurrentPlayer());
        manager.rollDice();                                       // red 1: last piece home
        manager.executeMove(manager.getLegalMoves().get(0));

        assertEquals(List.of(red), game.getFinishingOrder());
        assertEquals(GameStatus.ACTIVE, game.getStatus());
        assertSame(green, game.getCurrentPlayer());
    }

    // ----- helpers -----

    /** A green route index whose square and the square 3 ahead are clear of red's path 18..24. */
    private static int freeGreenIndex(Setup s) {
        List<Integer> red = s.board.getRoute(PlayerColor.RED);
        List<Integer> green = s.board.getRoute(PlayerColor.GREEN);
        for (int i = 5; i < 40; i++) {
            int from = green.get(i);
            int to = green.get(i + 3);
            if (!red.subList(18, 25).contains(from) && !red.subList(18, 25).contains(to)
                    && !(s.board.getSquare(to) instanceof StartSquare)
                    && !(s.board.getSquare(to) instanceof ArrowSquare)) {
                return i;
            }
        }
        throw new AssertionError("no free green square found");
    }

    private static Move moveOf(GameManager manager, Piece piece) {
        return manager.getLegalMoves().stream().filter(m -> m.getPiece() == piece).findFirst().orElseThrow();
    }

    private static final class Setup {
        final GameManager manager;
        final Game game;
        final Board board;
        final Player red;
        final Player green;
        final Piece piece;

        Setup(GameRulesConfig rules, int... dice) {
            manager = new GameManager(scripted(dice), rules, List::of);
            Map<PlayerColor, String> names = new LinkedHashMap<>();
            names.put(PlayerColor.RED, "red");
            names.put(PlayerColor.GREEN, "green");
            game = manager.startGame(new GameSetting(Difficulty.EASY, names));
            board = game.getBoard();
            red = game.getPlayers().get(0);
            green = game.getPlayers().get(1);
            piece = red.getPieces().get(0);
            piece.moveTo(START);
            Square square = board.getSquareAt(PlayerColor.RED, SURPRISE);
            board.replaceSquare(new SurpriseSquare(square.getId(), square.getRow(), square.getColumn()));
        }

        Move moveOf(Piece moving) {
            return TurnOrderEdgeCasesTest.moveOf(manager, moving);
        }

        Move castleExit() {
            return manager.getLegalMoves().stream().filter(Move::isCastleExit).findFirst().orElseThrow();
        }
    }

    /** Rule values whose surprise draws follow the given list. */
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

    /** A random source whose nextInt returns the given values in order (die face = value + 1). */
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
