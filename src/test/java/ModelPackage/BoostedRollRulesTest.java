package ModelPackage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Iteration 2 roll rules with a Boost / UltraBoost die (SRS FR-MOV-01, FR-TRN-03, FR-TRN-05):
 * leaving the castle ignores N, a shared-track piece cannot move when M = 0, and S = 6 still
 * gives another roll when M = 0.
 */
class BoostedRollRulesTest {

    @Test
    void castleExitIgnoresNEvenWhenMovementIsZero() {
        Game game = newGame(Difficulty.MEDIUM);
        DiceRoll roll = new DiceRoll(6, 1, RollType.NORMAL);
        assertEquals(0, roll.getMovementValue());

        List<Move> moves = game.getBoard().getLegalMoves(game, roll);

        assertEquals(GameRulesConfig.PIECES_PER_PLAYER, moves.size());
        for (Move move : moves) {
            assertTrue(move.isCastleExit());
            assertEquals(0, move.getDestinationIndex(), "the piece enters its start square");
        }
    }

    @Test
    void castleExitLandsOnTheStartSquareWhateverTheMovementValue() {
        Game game = newGame(Difficulty.HARD);
        DiceRoll roll = new DiceRoll(6, 6, RollType.NORMAL);
        assertEquals(30, roll.getMovementValue());

        for (Move move : game.getBoard().getLegalMoves(game, roll)) {
            assertTrue(move.isCastleExit());
            assertEquals(0, move.getDestinationIndex());
        }
    }

    @Test
    void sharedTrackPieceCannotMoveWhenMovementIsZeroButHomePathPieceMovesByS() {
        Game game = newGame(Difficulty.MEDIUM);
        Board board = game.getBoard();
        Player red = game.getCurrentPlayer();
        Piece onTrack = red.getPieces().get(0);
        Piece onHomePath = red.getPieces().get(1);
        int firstHomeIndex = board.getRoute(PlayerColor.RED).size() - 6;
        onTrack.moveTo(10);
        onHomePath.moveTo(firstHomeIndex);

        List<Move> moves = board.getLegalMoves(game, new DiceRoll(4, 1, RollType.NORMAL));

        assertEquals(1, moves.size(), "only the home-path piece can move");
        assertSame(onHomePath, moves.get(0).getPiece());
        assertEquals(firstHomeIndex + 4, moves.get(0).getDestinationIndex());
    }

    @Test
    void sixWithZeroMovementAndNoLegalMoveStillGivesAnotherRoll() {
        // Steps die 6 (nextInt = 5), Boost die 1 (nextInt = 0): M = 0.
        GameManager manager = new GameManager(scripted(5, 0));
        Game game = manager.startGame(settings(Difficulty.MEDIUM));
        Player red = game.getCurrentPlayer();
        placeAllPiecesOnTrack(red);

        DiceRoll roll = manager.rollDice();

        assertEquals(6, roll.getStepsResult());
        assertEquals(0, roll.getMovementValue());
        assertSame(red, game.getCurrentPlayer(), "S = 6 keeps the turn even when M = 0");
        assertEquals(TurnStatus.AWAITING_ROLL, game.getTurnStatus());
    }

    @Test
    void zeroMovementWithoutSixPassesTheTurn() {
        // Steps die 4 (nextInt = 3), Boost die 1 (nextInt = 0): M = 0.
        GameManager manager = new GameManager(scripted(3, 0));
        Game game = manager.startGame(settings(Difficulty.MEDIUM));
        Player red = game.getCurrentPlayer();
        Player green = game.getPlayers().get(1);
        placeAllPiecesOnTrack(red);

        manager.rollDice();

        assertSame(green, game.getCurrentPlayer());
        assertEquals(TurnStatus.AWAITING_ROLL, game.getTurnStatus());
    }

    @Test
    void castleExitWithZeroMovementIsFollowedByAnotherRoll() {
        // Hard: steps die 6, UltraBoost die 1 (M = 0); then steps die 2, UltraBoost die 3.
        GameManager manager = new GameManager(scripted(5, 0, 1, 2));
        Game game = manager.startGame(settings(Difficulty.HARD));
        Player red = game.getCurrentPlayer();

        manager.rollDice();
        assertEquals(TurnStatus.AWAITING_MOVE, game.getTurnStatus());
        Move exit = manager.getLegalMoves().get(0);
        assertTrue(exit.isCastleExit());
        manager.executeMove(exit);

        assertEquals(0, exit.getPiece().getPathIndex());
        assertSame(red, game.getCurrentPlayer(), "S = 6 gives another roll after leaving the castle");
        DiceRoll second = manager.rollDice();
        assertEquals(2, second.getStepsResult());
        assertEquals(3, second.getSpecialResult());
        assertEquals(4, second.getMovementValue());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 6})
    void twoUnplayableSixesStillCancelThirdSixRegardlessOfUltraBoost(int thirdFace) {
        GameManager manager = new GameManager(scripted(5, 0, 5, 0, 5, thirdFace - 1));
        Game game = manager.startGame(settings(Difficulty.HARD));
        Player red = game.getCurrentPlayer();
        placeAllPiecesOnTrack(red);
        List<Integer> before = red.getPieces().stream().map(Piece::getPathIndex).toList();

        for (int i = 0; i < 2; i++) {
            assertEquals(0, manager.rollDice().getMovementValue());
            assertSame(red, game.getCurrentPlayer());
            assertEquals(TurnStatus.AWAITING_ROLL, game.getTurnStatus());
        }
        DiceRoll third = manager.rollDice();

        assertTrue(third.isSix());
        assertEquals(thirdFace, third.getSpecialResult());
        assertNull(game.getCurrentRoll());
        assertTrue(manager.getLegalMoves().isEmpty());
        assertSame(game.getPlayers().get(1), game.getCurrentPlayer());
        assertEquals(before, red.getPieces().stream().map(Piece::getPathIndex).toList());
    }

    // ----- helpers -----

    private static Game newGame(Difficulty difficulty) {
        DifficultyConfig config = DifficultyConfig.forDifficulty(difficulty);
        Board board = new BoardFactory(new Random(42)).createBoard(config);
        Player red = new Player("red", PlayerColor.RED);
        Player green = new Player("green", PlayerColor.GREEN);
        return new Game(config, board, List.of(red, green));
    }

    private static void placeAllPiecesOnTrack(Player player) {
        int index = 10;
        for (Piece piece : player.getPieces()) {
            piece.moveTo(index++);
        }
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

    private static GameSetting settings(Difficulty difficulty) {
        Map<PlayerColor, String> players = new LinkedHashMap<>();
        players.put(PlayerColor.RED, "red");
        players.put(PlayerColor.GREEN, "green");
        return new GameSetting(difficulty, players);
    }
}
