package ModelPackage;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DoubleBlockPriorityTest {
    private final DifficultyConfig config = DifficultyConfig.forDifficulty(Difficulty.EASY);
    private final Board board = new BoardFactory(new Random(42)).createBoard(config);
    private final Player red = new Player("Red", PlayerColor.RED);
    private final Player green = new Player("Green", PlayerColor.GREEN);
    private final Player blue = new Player("Blue", PlayerColor.BLUE);
    private final Game game = new Game(config, board, List.of(red, green, blue));
    private final List<Piece> pieces = red.getPieces();

    private List<Move> moves(int steps) {
        return board.getLegalMoves(game, new DiceRoll(steps, null, RollType.NORMAL));
    }

    // Green's protected start square is index 13 on Red's Easy route.
    private void blockGreenStart() {
        green.getPieces().get(0).moveTo(0);
        green.getPieces().get(1).moveTo(0);
    }

    private void assertChoices(List<Move> moves, Piece... expected) {
        assertEquals(expected.length, moves.size());
        assertEquals(Set.of(expected), Set.copyOf(moves.stream().map(Move::getPiece).toList()));
    }

    @Test
    void differentOwnersSharingAProtectedSquareDoNotFormABlock() {
        pieces.get(0).moveTo(11);
        green.getPieces().get(0).moveTo(0);
        int start = board.getRoute(PlayerColor.GREEN).get(0);
        int blueIndex = board.getRoute(PlayerColor.BLUE).indexOf(start);
        assertTrue(blueIndex >= 0);
        blue.getPieces().get(0).moveTo(blueIndex);

        List<Move> choices = moves(2);
        assertChoices(choices, pieces.get(0));
        assertFalse(choices.get(0).isPartial());
        board.applyMove(game, choices.get(0));
        assertEquals(13, pieces.get(0).getPathIndex());
        assertEquals(blueIndex, blue.getPieces().get(0).getPathIndex());
        assertEquals(0, green.getPieces().get(0).getPathIndex());
    }

    @Test
    void fourPieceBlockPersistsUntilOnlyOnePieceRemains() {
        pieces.get(0).moveTo(12);
        green.getPieces().forEach(piece -> piece.moveTo(0));
        for (int count = 4; count >= 2; count--) {
            assertTrue(moves(2).isEmpty(), "Block size " + count);
            green.getPieces().get(count - 1).moveTo(5);
        }
        List<Move> choices = moves(2);
        assertChoices(choices, pieces.get(0));
        assertEquals(14, choices.get(0).getDestinationIndex());
        assertFalse(choices.get(0).isPartial());
    }

    @Test
    void allPositivePartialMovesRemainWhenNoneCanFinishTheRoll() {
        blockGreenStart();
        pieces.get(0).moveTo(9);
        pieces.get(1).moveTo(11);
        pieces.get(2).moveTo(12);

        List<Move> choices = moves(4);
        assertChoices(choices, pieces.get(0), pieces.get(1));
        for (Move move : choices) {
            assertTrue(move.isPartial());
            assertEquals(12, move.getDestinationIndex());
            assertEquals(board.getRoute(PlayerColor.RED).subList(move.getPiece().getPathIndex() + 1, 13),
                    move.getPath().stream().map(Square::getId).toList());
        }
    }

    @Test
    void fullMovesBreakingOwnBlockExcludePartialMovesBeforeAndAfterThem() {
        blockGreenStart();
        pieces.get(0).moveTo(10);
        pieces.get(1).moveTo(20);
        pieces.get(2).moveTo(20);
        pieces.get(3).moveTo(11);

        List<Move> choices = moves(4);
        assertChoices(choices, pieces.get(1), pieces.get(2));
        assertTrue(choices.stream().allMatch(m -> !m.isPartial() && m.getDestinationIndex() == 24));
    }

    @Test
    void legalCastleExitsExcludePartialTrackMoveOnSix() {
        blockGreenStart();
        pieces.get(0).moveTo(10);
        List<Move> choices = moves(6);
        assertChoices(choices, pieces.get(1), pieces.get(2), pieces.get(3));
        assertTrue(choices.stream().allMatch(Move::isCastleExit));
    }

    @Test
    void blockedCastleExitLeavesPartialMoveUpToFirstBlockAvailable() {
        blockGreenStart();
        pieces.get(0).moveTo(10);
        int redStart = board.getRoute(PlayerColor.RED).get(0);
        int index = board.getRoute(PlayerColor.GREEN).indexOf(redStart);
        assertTrue(index >= 0);
        green.getPieces().get(2).moveTo(index);
        green.getPieces().get(3).moveTo(index);

        List<Move> choices = moves(6);
        assertChoices(choices, pieces.get(0));
        assertTrue(choices.get(0).isPartial());
        board.applyMove(game, choices.get(0));
        assertEquals(12, pieces.get(0).getPathIndex());
    }

    @Test
    void exactHomeFinishTakesPriorityOverPartialTrackMove() {
        blockGreenStart();
        int finish = board.getRoute(PlayerColor.RED).size() - 1;
        pieces.get(0).moveTo(10);
        pieces.get(1).moveTo(finish - 4);

        List<Move> choices = moves(4);
        assertChoices(choices, pieces.get(1));
        assertEquals(finish, choices.get(0).getDestinationIndex());
        assertFalse(choices.get(0).isPartial());
    }

    @Test
    void homeOvershootDoesNotSuppressPartialTrackMove() {
        blockGreenStart();
        pieces.get(0).moveTo(10);
        pieces.get(1).moveTo(board.getRoute(PlayerColor.RED).size() - 2);

        List<Move> choices = moves(4);
        assertChoices(choices, pieces.get(0));
        assertTrue(choices.get(0).isPartial());
        assertEquals(12, choices.get(0).getDestinationIndex());
    }
}
