package ModelPackage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Acceptance test US 5 (WORK_PLAN §3): movement and capture scenarios not covered elsewhere.
 * SRS: FR-MOV-01 (choice), FR-MOV-03, FR-CAP-03, FR-CAP-04, FR-CAP-09.
 * FR-MOV-02/04/05/06, FR-CAP-01/02/05/06 are covered by NoLegalMoveTurnTest, MovementValueTest,
 * BoardTest, BoardEdgeCasesTest and CaptureTest.
 */
class US5MovementAndCaptureAcceptanceTest {

    private Player green;
    private Player red;
    private Game game;
    private Board board;

    @BeforeEach
    void setUp() {
        // Green plays first, so getLegalMoves is asked for green.
        green = new Player("Daria", PlayerColor.GREEN);
        red = new Player("Roni", PlayerColor.RED);
        DifficultyConfig config = DifficultyConfig.forDifficulty(Difficulty.EASY);
        board = new BoardFactory(new Random(42)).createBoard(config);
        game = new Game(config, board, List.of(green, red));
    }

    private static DiceRoll roll(int steps) {
        return new DiceRoll(steps, null, RollType.NORMAL);
    }

    /** Index on green's route of the square at the given index on red's route. */
    private int greenIndexOf(int redIndex) {
        return board.getRoute(PlayerColor.GREEN).indexOf(board.getRoute(PlayerColor.RED).get(redIndex));
    }

    /**
     * A red route index whose square is a regular shared square, with the six squares before it
     * (on green's route) also on green's shared track and unprotected-or-not irrelevant.
     */
    private int regularBlockIndex() {
        List<Integer> redRoute = board.getRoute(PlayerColor.RED);
        for (int redIndex = 10; redIndex < redRoute.size() - 7; redIndex++) {
            int greenIndex = greenIndexOf(redIndex);
            if (board.getSquareAt(PlayerColor.RED, redIndex) instanceof RegularSquare
                    && greenIndex >= 8 && !board.isHomePath(PlayerColor.GREEN, greenIndex + 6)) {
                return redIndex;
            }
        }
        throw new IllegalStateException("No suitable square on this board");
    }

    // ----- FR-MOV-01: with S = 6 the player chooses between castle exit and another piece -----

    @Test
    void sixOffersBothCastleExitAndBoardPiece() {
        Piece onBoard = green.getPieces().get(0);
        onBoard.moveTo(5);

        List<Move> moves = board.getLegalMoves(game, roll(6));

        assertTrue(moves.stream().anyMatch(Move::isCastleExit), "castle exit offered");
        assertTrue(moves.stream().anyMatch(m -> m.getPiece() == onBoard && !m.isCastleExit()),
                "board piece move offered");
    }

    // ----- FR-MOV-03: own arrow leads into the home column -----

    @Test
    void ownArrowLeadsIntoTheHomeColumn() {
        int arrowIndex = board.getRoute(PlayerColor.GREEN).size() - 1 - 6;
        Piece piece = green.getPieces().get(0);
        piece.moveTo(arrowIndex - 1);

        List<Move> moves = board.getLegalMoves(game, roll(3));
        assertEquals(1, moves.size());
        board.applyMove(game, moves.get(0));

        assertEquals(arrowIndex + 2, piece.getPathIndex());
        assertTrue(board.isHomePath(PlayerColor.GREEN, piece.getPathIndex()));
    }

    // ----- FR-CAP-03 / FR-CAP-04: double block -----

    @Test
    void opponentCannotLandOnADoubleBlock() {
        int blockRed = regularBlockIndex();
        red.getPieces().get(0).moveTo(blockRed);
        red.getPieces().get(1).moveTo(blockRed);

        Piece mover = green.getPieces().get(0);
        int blockGreen = greenIndexOf(blockRed);
        mover.moveTo(blockGreen - 3);

        List<Move> moves = board.getLegalMoves(game, roll(3));

        assertTrue(moves.stream().noneMatch(m -> m.getDestinationIndex() == blockGreen),
                "no move may land on the block");
    }

    @Test
    void opponentCannotPassThroughADoubleBlock() {
        int blockRed = regularBlockIndex();
        red.getPieces().get(0).moveTo(blockRed);
        red.getPieces().get(1).moveTo(blockRed);

        Piece mover = green.getPieces().get(0);
        int blockGreen = greenIndexOf(blockRed);
        mover.moveTo(blockGreen - 2);

        List<Move> moves = board.getLegalMoves(game, roll(5));

        assertTrue(moves.stream().allMatch(m -> m.getDestinationIndex() < blockGreen),
                "no move may pass the block");
    }

    @Test
    void ownerMayPassAndLandOnTheirOwnBlock() {
        Piece first = green.getPieces().get(0);
        Piece second = green.getPieces().get(1);
        Piece mover = green.getPieces().get(2);
        first.moveTo(20);
        second.moveTo(20);
        mover.moveTo(17);

        List<Move> moves = board.getLegalMoves(game, roll(5));
        assertTrue(moves.stream().anyMatch(m -> m.getPiece() == mover && m.getDestinationIndex() == 22),
                "own piece passes its block");
        assertTrue(board.getLegalMoves(game, roll(3)).stream()
                .anyMatch(m -> m.getPiece() == mover && m.getDestinationIndex() == 20),
                "own piece joins its block");
    }

    @Test
    void blockOfThreeStillBlocksAfterOnePieceLeaves() {
        int blockRed = regularBlockIndex();
        red.getPieces().get(0).moveTo(blockRed);
        red.getPieces().get(1).moveTo(blockRed);
        red.getPieces().get(2).moveTo(blockRed);
        red.getPieces().get(2).moveTo(blockRed + 1);

        Piece mover = green.getPieces().get(0);
        int blockGreen = greenIndexOf(blockRed);
        mover.moveTo(blockGreen - 3);

        assertTrue(board.getLegalMoves(game, roll(3)).stream()
                .noneMatch(m -> m.getDestinationIndex() == blockGreen),
                "two remaining pieces still form a block");
    }

    // ----- FR-CAP-09: a block does not excuse skipping a legal move -----

    @Test
    void ifOnlyBlockPiecesCanMoveOneOfThemMustMove() {
        Piece first = green.getPieces().get(0);
        Piece second = green.getPieces().get(1);
        first.moveTo(20);
        second.moveTo(20);

        List<Move> moves = board.getLegalMoves(game, roll(4));

        assertFalse(moves.isEmpty(), "a legal move exists, so the player must move");
        assertTrue(moves.stream().allMatch(m -> m.getPiece() == first || m.getPiece() == second));
    }
}
