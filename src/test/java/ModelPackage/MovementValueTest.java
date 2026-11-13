package ModelPackage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * FR-MOV-04: a piece in its home path moves by S; a piece on the shared track moves by M.
 */
class MovementValueTest {

    /** S = 2, N = 6 -> M = S * (N - 1) = 10. */
    private static final DiceRoll ROLL = new DiceRoll(2, 6, RollType.NORMAL);

    private Player red;
    private Game game;
    private Board board;
    private int firstHomeIndex;

    @BeforeEach
    void setUp() {
        red = new Player("red", PlayerColor.RED);
        Player green = new Player("green", PlayerColor.GREEN);
        DifficultyConfig config = DifficultyConfig.forDifficulty(Difficulty.EASY);
        board = new BoardFactory(new Random(42)).createBoard(config);
        game = new Game(config, board, List.of(red, green));
        firstHomeIndex = board.getRoute(PlayerColor.RED).size() - config.getHomePathLength();
        assertEquals(10, ROLL.getMovementValue());
    }

    @Test
    void sharedTrackPieceMovesByMovementValue() {
        Piece piece = red.getPieces().get(0);
        piece.moveTo(10);
        assertEquals(PieceStatus.SHARED_TRACK, piece.getStatus(board, PlayerColor.RED));

        Move move = onlyMoveOf(piece);

        assertEquals(10 + 10, move.getDestinationIndex());
    }

    @Test
    void homePathPieceMovesByStepsResult() {
        Piece piece = red.getPieces().get(0);
        piece.moveTo(firstHomeIndex);
        assertEquals(PieceStatus.HOME_PATH, piece.getStatus(board, PlayerColor.RED));

        // M = 10 would overshoot the home column; S = 2 is used instead.
        Move move = onlyMoveOf(piece);

        assertEquals(firstHomeIndex + 2, move.getDestinationIndex());
    }

    @Test
    void sameRollGivesDifferentDistancesForSharedTrackAndHomePathPieces() {
        Piece onTrack = red.getPieces().get(0);
        Piece inHomePath = red.getPieces().get(1);
        onTrack.moveTo(10);
        inHomePath.moveTo(firstHomeIndex + 1);

        List<Move> moves = board.getLegalMoves(game, ROLL);

        assertEquals(2, moves.size());
        assertEquals(20, moveOf(moves, onTrack).getDestinationIndex());
        assertEquals(firstHomeIndex + 3, moveOf(moves, inHomePath).getDestinationIndex());
    }

    @Test
    void sharedTrackPieceEnteringHomePathMovesByMovementValue() {
        Piece piece = red.getPieces().get(0);
        int from = firstHomeIndex - 4; // still on the shared track
        piece.moveTo(from);
        assertEquals(PieceStatus.SHARED_TRACK, piece.getStatus(board, PlayerColor.RED));

        DiceRoll roll = new DiceRoll(3, 3, RollType.NORMAL); // M = 6, S = 3
        List<Move> moves = board.getLegalMoves(game, roll);

        assertEquals(1, moves.size());
        assertEquals(from + 6, moves.get(0).getDestinationIndex());
        assertTrue(board.isHomePath(PlayerColor.RED, moves.get(0).getDestinationIndex()));
    }

    // ----- helpers -----

    private Move onlyMoveOf(Piece piece) {
        List<Move> moves = board.getLegalMoves(game, ROLL);
        assertEquals(1, moves.size());
        assertSame(piece, moves.get(0).getPiece());
        return moves.get(0);
    }

    private static Move moveOf(List<Move> moves, Piece piece) {
        return moves.stream()
                .filter(move -> move.getPiece() == piece)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no legal move for the piece"));
    }
}
