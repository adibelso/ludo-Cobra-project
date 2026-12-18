package ModelPackage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Movement caused by a question or a surprise (SRS FR-MOV-05, FR-MOV-07, FR-CAP-01, FR-CAP-07):
 * {@link Board#moveSpecial}, {@link Board#canMoveSpecial} and {@link Board#sendDirectHome}.
 * Red's route on the Easy board: index 0 is the start square, 51 to 56 are the home column and
 * 56 is the final home square. Green pieces are placed on red indices 14 to 50, the part of the
 * shared track that both colours walk.
 */
class SpecialMovementTest {

    private Player red;
    private Player green;
    private Game game;
    private Board board;

    @BeforeEach
    void setUp() {
        red = new Player("red", PlayerColor.RED);
        green = new Player("green", PlayerColor.GREEN);
        DifficultyConfig config = DifficultyConfig.forDifficulty(Difficulty.EASY);
        board = new BoardFactory(new Random(42)).createBoard(config);
        game = new Game(config, board, List.of(red, green));
    }

    // ----- forward -----

    @Test
    void forwardMovementMovesTheGivenSteps() {
        Piece piece = red.getPieces().get(0);
        piece.moveTo(20);

        assertTrue(board.moveSpecial(game, piece, PlayerColor.RED, 3));

        assertEquals(23, piece.getPathIndex());
    }

    @Test
    void forwardMovementStopsBeforeAnOpponentBlock() {
        Piece piece = red.getPieces().get(0);
        piece.moveTo(20);
        placeGreenBlockOnRedIndex(22);

        assertTrue(board.moveSpecial(game, piece, PlayerColor.RED, 3));

        assertEquals(21, piece.getPathIndex(), "remaining steps are discarded (FR-CAP-07)");
    }

    @Test
    void adjacentBlockAheadKeepsThePieceInPlace() {
        Piece piece = red.getPieces().get(0);
        piece.moveTo(20);
        placeGreenBlockOnRedIndex(21);

        assertFalse(board.moveSpecial(game, piece, PlayerColor.RED, 2));

        assertEquals(20, piece.getPathIndex());
    }

    @Test
    void forwardMovementThatWouldOvershootHomeKeepsThePieceInPlace() {
        int finalIndex = finalIndex();
        Piece piece = red.getPieces().get(0);
        piece.moveTo(finalIndex - 1);

        assertFalse(board.moveSpecial(game, piece, PlayerColor.RED, 2), "FR-MOV-05");
        assertEquals(finalIndex - 1, piece.getPathIndex());

        assertTrue(board.moveSpecial(game, piece, PlayerColor.RED, 1), "an exact count still reaches home");
        assertTrue(piece.isFinished(board, PlayerColor.RED));
    }

    @Test
    void forwardMovementEndingOnALoneOpponentCapturesIt() {
        Piece piece = red.getPieces().get(0);
        Piece victim = green.getPieces().get(0);
        makeRegular(23);
        piece.moveTo(20);
        placeOnRedIndex(victim, PlayerColor.GREEN, 23);

        assertTrue(board.moveSpecial(game, piece, PlayerColor.RED, 3));

        assertTrue(victim.isInCastle(), "FR-CAP-01: question/surprise movement also captures");
    }

    // ----- backward -----

    @Test
    void backwardMovementMovesTheGivenStepsBack() {
        Piece piece = red.getPieces().get(0);
        piece.moveTo(30);

        assertTrue(board.moveSpecial(game, piece, PlayerColor.RED, -3));

        assertEquals(27, piece.getPathIndex());
    }

    @Test
    void backwardMovementStopsOnTheStartSquareAndNeverReturnsToTheCastle() {
        Piece piece = red.getPieces().get(0);
        piece.moveTo(2);

        assertTrue(board.moveSpecial(game, piece, PlayerColor.RED, -3));

        assertEquals(0, piece.getPathIndex(), "FR-MOV-07: stops on the start square");
        assertFalse(piece.isInCastle());
        assertFalse(board.moveSpecial(game, piece, PlayerColor.RED, -1), "nothing behind the start square");
    }

    @Test
    void pieceInTheHomeColumnIsNeverMovedBackward() {
        int firstHomeIndex = finalIndex() - homePathLength() + 1;
        Piece piece = red.getPieces().get(0);
        piece.moveTo(firstHomeIndex + 1);

        assertFalse(board.moveSpecial(game, piece, PlayerColor.RED, -3), "FR-MOV-07");

        assertEquals(firstHomeIndex + 1, piece.getPathIndex());
    }

    @Test
    void backwardMovementStopsBeforeAnOpponentBlockBehind() {
        Piece piece = red.getPieces().get(0);
        piece.moveTo(30);
        placeGreenBlockOnRedIndex(28);

        assertTrue(board.moveSpecial(game, piece, PlayerColor.RED, -3));

        assertEquals(29, piece.getPathIndex(), "FR-CAP-07 applies in both directions");
    }

    @Test
    void adjacentBlockBehindKeepsThePieceInPlace() {
        Piece piece = red.getPieces().get(0);
        piece.moveTo(30);
        placeGreenBlockOnRedIndex(29);

        assertFalse(board.moveSpecial(game, piece, PlayerColor.RED, -3));

        assertEquals(30, piece.getPathIndex());
    }

    @Test
    void backwardMovementEndingOnALoneOpponentCapturesIt() {
        Piece piece = red.getPieces().get(0);
        Piece victim = green.getPieces().get(0);
        makeRegular(27);
        piece.moveTo(30);
        placeOnRedIndex(victim, PlayerColor.GREEN, 27);

        assertTrue(board.moveSpecial(game, piece, PlayerColor.RED, -3));

        assertTrue(victim.isInCastle(), "FR-CAP-01 applies to backward movement too");
    }

    // ----- pieces that never move -----

    @Test
    void piecesInTheCastleFinishedPiecesAndZeroStepsDoNotMove() {
        Piece inCastle = red.getPieces().get(0);
        Piece finished = red.getPieces().get(1);
        Piece onTrack = red.getPieces().get(2);
        finished.moveTo(finalIndex());
        onTrack.moveTo(10);

        assertFalse(board.moveSpecial(game, inCastle, PlayerColor.RED, 3));
        assertFalse(board.moveSpecial(game, finished, PlayerColor.RED, -3));
        assertFalse(board.moveSpecial(game, onTrack, PlayerColor.RED, 0));
        assertTrue(inCastle.isInCastle());
        assertEquals(finalIndex(), finished.getPathIndex());
        assertEquals(10, onTrack.getPathIndex());
    }

    @Test
    void canMoveSpecialAnswersWithoutMovingThePiece() {
        Piece piece = red.getPieces().get(0);
        piece.moveTo(30);
        placeGreenBlockOnRedIndex(29);

        assertFalse(board.canMoveSpecial(game, piece, PlayerColor.RED, -1));
        assertTrue(board.canMoveSpecial(game, piece, PlayerColor.RED, 2));
        assertEquals(30, piece.getPathIndex());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 1})
    void shortenedMoveCapturesOnlyOnTheActualLandingSquare(int direction) {
        Piece mover = red.getPieces().get(0);
        mover.moveTo(20);
        int landing = 20 + direction;
        int block = 20 + 2 * direction;
        int requested = 20 + 3 * direction;
        makeRegular(landing);
        makeRegular(requested);
        Piece victim = green.getPieces().get(0);
        Piece beyondBlock = green.getPieces().get(1);
        placeOnRedIndex(victim, PlayerColor.GREEN, landing);
        placeGreenBlockOnRedIndex(block);
        placeOnRedIndex(beyondBlock, PlayerColor.GREEN, requested);

        assertTrue(board.moveSpecial(game, mover, PlayerColor.RED, 3 * direction));

        assertEquals(landing, mover.getPathIndex());
        assertTrue(victim.isInCastle());
        assertSame(board.getSquareAt(PlayerColor.RED, requested), beyondBlock.getCurrentSquare(board, PlayerColor.GREEN));
        for (Piece blocker : green.getPieces().subList(2, 4)) {
            assertSame(board.getSquareAt(PlayerColor.RED, block), blocker.getCurrentSquare(board, PlayerColor.GREEN));
        }
    }

    // ----- direct home -----

    @Test
    void directHomeIgnoresBlocksAndTheExactCountRule() {
        Piece piece = red.getPieces().get(0);
        piece.moveTo(30);
        placeGreenBlockOnRedIndex(31);

        board.sendDirectHome(game, piece, PlayerColor.RED);

        assertTrue(piece.isFinished(board, PlayerColor.RED), "FR-CAP-07: the direct-home surprise ignores blocks");
    }

    @Test
    void directHomeDoesNotMoveAPieceInTheCastle() {
        Piece piece = red.getPieces().get(0);

        board.sendDirectHome(game, piece, PlayerColor.RED);

        assertTrue(piece.isInCastle());
    }

    // ----- helpers -----

    private int finalIndex() {
        return board.getRoute(PlayerColor.RED).size() - 1;
    }

    private int homePathLength() {
        return DifficultyConfig.forDifficulty(Difficulty.EASY).getHomePathLength();
    }

    /** Places a green piece on the square at red's route index. */
    private void placeOnRedIndex(Piece piece, PlayerColor owner, int redIndex) {
        int squareId = board.getRoute(PlayerColor.RED).get(redIndex);
        piece.moveTo(board.getRoute(owner).indexOf(squareId));
    }

    /** Two green pieces on one square form a double block (FR-CAP-03). */
    private void placeGreenBlockOnRedIndex(int redIndex) {
        placeOnRedIndex(green.getPieces().get(2), PlayerColor.GREEN, redIndex);
        placeOnRedIndex(green.getPieces().get(3), PlayerColor.GREEN, redIndex);
    }

    /** Makes the square at red's route index an unprotected regular square. */
    private void makeRegular(int redIndex) {
        Square square = board.getSquareAt(PlayerColor.RED, redIndex);
        board.replaceSquare(new RegularSquare(square.getId(), square.getRow(), square.getColumn()));
    }
}
