package ModelPackage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * FR-CAP-01: landing on an unprotected square that holds exactly one opponent piece sends it to its castle.
 * FR-CAP-02: no capture on start, safe or home squares.
 */
class CaptureTest {

    private static final int STEPS = 3;

    private Player red;
    private Player green;
    private Player yellow;
    private Game game;
    private Board board;

    @BeforeEach
    void setUp() {
        red = new Player("red", PlayerColor.RED);
        green = new Player("green", PlayerColor.GREEN);
        yellow = new Player("yellow", PlayerColor.YELLOW);
        DifficultyConfig config = DifficultyConfig.forDifficulty(Difficulty.EASY);
        board = new BoardFactory(new Random(42)).createBoard(config);
        game = new Game(config, board, List.of(red, green, yellow));
    }

    // ----- FR-CAP-01 -----

    @Test
    void singleOpponentOnRegularSquareIsCaptured() {
        int target = firstSharedIndexOf(RegularSquare.class);
        Piece mover = red.getPieces().get(0);
        Piece victim = green.getPieces().get(0);
        mover.moveTo(target - STEPS);
        placeOn(victim, PlayerColor.GREEN, target);

        moveRed(mover, STEPS);

        assertEquals(target, mover.getPathIndex());
        assertTrue(victim.isInCastle(), "opponent on a regular square is captured");
    }

    @Test
    void singleOpponentOnAnotherColoursArrowSquareIsCaptured() {
        int yellowArrowId = board.getRoute(PlayerColor.YELLOW).get(
                board.getRoute(PlayerColor.YELLOW).size() - 1 - homePathLength());
        Square arrow = board.getSquare(yellowArrowId);
        assertInstanceOf(ArrowSquare.class, arrow);
        assertFalse(arrow.isProtected());

        int target = board.getRoute(PlayerColor.RED).indexOf(yellowArrowId);
        Piece mover = red.getPieces().get(0);
        Piece victim = green.getPieces().get(0);
        mover.moveTo(target - STEPS);
        placeOn(victim, PlayerColor.GREEN, target);

        moveRed(mover, STEPS);

        assertTrue(victim.isInCastle(), "arrow squares are unprotected");
    }

    @Test
    void noCaptureWhenTwoOpponentsOfDifferentColoursShareTheSquare() {
        int target = firstSharedIndexOf(RegularSquare.class);
        Piece mover = red.getPieces().get(0);
        Piece greenPiece = green.getPieces().get(0);
        Piece yellowPiece = yellow.getPieces().get(0);
        mover.moveTo(target - STEPS);
        placeOn(greenPiece, PlayerColor.GREEN, target);
        placeOn(yellowPiece, PlayerColor.YELLOW, target);

        moveRed(mover, STEPS);

        assertEquals(target, mover.getPathIndex());
        assertFalse(greenPiece.isInCastle());
        assertFalse(yellowPiece.isInCastle());
    }

    // ----- FR-CAP-02 -----

    @Test
    void noCaptureOnOpponentsStartSquare() {
        int greenStartId = board.getRoute(PlayerColor.GREEN).get(0);
        assertInstanceOf(StartSquare.class, board.getSquare(greenStartId));
        int target = board.getRoute(PlayerColor.RED).indexOf(greenStartId);

        Piece mover = red.getPieces().get(0);
        Piece greenPiece = green.getPieces().get(0);
        mover.moveTo(target - STEPS);
        greenPiece.moveTo(0);

        moveRed(mover, STEPS);

        assertEquals(target, mover.getPathIndex());
        assertEquals(0, greenPiece.getPathIndex(), "start square is protected");
    }

    @Test
    void noCaptureOnOwnStartSquareWhenLeavingCastle() {
        int redStartId = board.getRoute(PlayerColor.RED).get(0);
        Piece greenPiece = green.getPieces().get(0);
        placeOnSquare(greenPiece, PlayerColor.GREEN, redStartId);
        int greenIndex = greenPiece.getPathIndex();

        Move exit = board.getLegalMoves(game, new DiceRoll(6, null, RollType.NORMAL)).get(0);
        assertTrue(exit.isCastleExit());
        board.applyMove(game, exit);

        assertEquals(0, exit.getPiece().getPathIndex());
        assertEquals(greenIndex, greenPiece.getPathIndex(), "start square is protected");
    }

    @Test
    void noCaptureOnSafeSquare() {
        int target = firstSharedIndexOf(SafeSquare.class);
        Piece mover = red.getPieces().get(0);
        Piece greenPiece = green.getPieces().get(0);
        mover.moveTo(target - STEPS);
        placeOn(greenPiece, PlayerColor.GREEN, target);
        int greenIndex = greenPiece.getPathIndex();

        moveRed(mover, STEPS);

        assertEquals(target, mover.getPathIndex());
        assertEquals(greenIndex, greenPiece.getPathIndex(), "safe square is protected");
    }

    @Test
    void homeSquaresAreProtectedAndNoOpponentCanBeCapturedThere() {
        for (Square square : board.getAllSquares()) {
            if (square instanceof HomeSquare) {
                assertTrue(square.isProtected(), "home square " + square.getId() + " is protected");
            }
        }

        // RED's home column is not on any opponent's route, so no opponent can stand there.
        List<Integer> redRoute = board.getRoute(PlayerColor.RED);
        List<Integer> redHome = redRoute.subList(redRoute.size() - homePathLength(), redRoute.size());
        for (PlayerColor other : List.of(PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE)) {
            for (int homeId : redHome) {
                assertFalse(board.getRoute(other).contains(homeId));
            }
        }

        // Moving into the home column leaves every opponent piece where it was.
        Piece mover = red.getPieces().get(0);
        mover.moveTo(redRoute.size() - homePathLength() - 1);
        Piece greenPiece = green.getPieces().get(0);
        greenPiece.moveTo(5);
        Piece yellowPiece = yellow.getPieces().get(0);
        yellowPiece.moveTo(5);

        moveRed(mover, 2);

        assertTrue(board.isHomePath(PlayerColor.RED, mover.getPathIndex()));
        assertEquals(5, greenPiece.getPathIndex());
        assertEquals(5, yellowPiece.getPathIndex());
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    void onlyStartSafeSurpriseAndHomeSquaresAreProtected(Difficulty difficulty) {
        Board generated = new BoardFactory(new Random(42))
                .createBoard(DifficultyConfig.forDifficulty(difficulty));
        for (Square square : generated.getAllSquares()) {
            boolean protectedType = square instanceof StartSquare || square instanceof SafeSquare
                    || square instanceof SurpriseSquare || square instanceof HomeSquare;
            assertEquals(protectedType, square.isProtected(),
                    () -> square.getClass().getSimpleName() + " " + square.getId());
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 1})
    void specialMoveOntoSafeSquarePreservesLoneOpponent(int steps) {
        int target = firstSharedIndexOf(SafeSquare.class);
        Piece mover = red.getPieces().get(0);
        Piece resident = green.getPieces().get(0);
        placeOn(resident, PlayerColor.GREEN, target);
        int original = resident.getPathIndex();
        mover.moveTo(target - steps);

        assertTrue(board.moveSpecial(game, mover, PlayerColor.RED, steps));
        assertEquals(target, mover.getPathIndex());
        assertEquals(original, resident.getPathIndex());
    }

    @Test
    void backwardMoveClampedAtOccupiedStartDoesNotCapture() {
        Piece mover = red.getPieces().get(0);
        Piece resident = green.getPieces().get(0);
        placeOn(resident, PlayerColor.GREEN, 0);
        int original = resident.getPathIndex();
        mover.moveTo(1);

        assertTrue(board.moveSpecial(game, mover, PlayerColor.RED, -3));
        assertEquals(0, mover.getPathIndex());
        assertEquals(original, resident.getPathIndex());
    }

    @Test
    void safeSquareBlockLetsResidentLeaveAndReopensWhenOneOwnerPieceLeaves() {
        int target = firstSharedIndexOf(SafeSquare.class);
        Piece first = red.getPieces().get(0);
        Piece second = red.getPieces().get(1);
        Piece resident = green.getPieces().get(0);
        Piece visitor = yellow.getPieces().get(0);
        first.moveTo(target);
        second.moveTo(target - 1);
        placeOn(resident, PlayerColor.GREEN, target);
        int greenIndex = resident.getPathIndex();
        int yellowIndex = board.getRoute(PlayerColor.YELLOW).indexOf(board.getRoute(PlayerColor.RED).get(target));
        visitor.moveTo(yellowIndex - 1);

        moveRed(second, 1);
        assertEquals(target, second.getPathIndex());
        assertEquals(greenIndex, resident.getPathIndex());
        assertFalse(board.moveSpecial(game, visitor, PlayerColor.YELLOW, 1));
        assertFalse(board.moveSpecial(game, visitor, PlayerColor.YELLOW, 2));
        assertEquals(yellowIndex - 1, visitor.getPathIndex());

        assertTrue(board.moveSpecial(game, resident, PlayerColor.GREEN, 1));
        assertEquals(greenIndex + 1, resident.getPathIndex());
        assertFalse(board.moveSpecial(game, visitor, PlayerColor.YELLOW, 1));

        moveRed(second, 1);
        assertEquals(target + 1, second.getPathIndex());
        assertTrue(board.moveSpecial(game, visitor, PlayerColor.YELLOW, 1));
        assertEquals(yellowIndex, visitor.getPathIndex());
        assertEquals(target, first.getPathIndex());
    }

    // ----- helpers -----

    private int homePathLength() {
        return DifficultyConfig.forDifficulty(Difficulty.EASY).getHomePathLength();
    }

    /**
     * First RED shared-track index (reachable by STEPS from the track) whose square is of the given
     * type and also lies on GREEN's and YELLOW's routes.
     */
    private int firstSharedIndexOf(Class<? extends Square> type) {
        List<Integer> redRoute = board.getRoute(PlayerColor.RED);
        int lastTrackIndex = redRoute.size() - homePathLength() - 1;
        for (int index = STEPS + 1; index <= lastTrackIndex; index++) {
            int id = redRoute.get(index);
            if (type.isInstance(board.getSquare(id))
                    && board.getRoute(PlayerColor.GREEN).contains(id)
                    && board.getRoute(PlayerColor.YELLOW).contains(id)) {
                return index;
            }
        }
        throw new AssertionError("seeded board has no shared " + type.getSimpleName());
    }

    /** Places a piece on the square found at RED's route index. */
    private void placeOn(Piece piece, PlayerColor owner, int redIndex) {
        placeOnSquare(piece, owner, board.getRoute(PlayerColor.RED).get(redIndex));
    }

    private void placeOnSquare(Piece piece, PlayerColor owner, int squareId) {
        int index = board.getRoute(owner).indexOf(squareId);
        assertTrue(index >= 0, "square " + squareId + " is not on " + owner + "'s route");
        piece.moveTo(index);
    }

    /** RED (the current player) moves the given piece with a plain roll of S = steps. */
    private void moveRed(Piece piece, int steps) {
        assertSame(red, game.getCurrentPlayer());
        Move move = board.getLegalMoves(game, new DiceRoll(steps, null, RollType.NORMAL)).stream()
                .filter(candidate -> candidate.getPiece() == piece)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no legal move for the piece"));
        assertFalse(move.isPartial());
        board.applyMove(game, move);
    }
}
