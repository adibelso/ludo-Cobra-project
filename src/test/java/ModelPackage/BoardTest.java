
package ModelPackage;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class BoardTest {

    private Game createGame(Player red, Player green) {
        DifficultyConfig config =
                DifficultyConfig.forDifficulty(Difficulty.EASY);

        Board board = new BoardFactory(new Random(42))
                .createBoard(config);

        return new Game(config, board, List.of(red, green));
    }

    private DiceRoll roll(int steps) {
        return new DiceRoll(steps, null, RollType.NORMAL);
    }

    @Test
    void castleExitRequiresSix() {
        Game game = createGame(
                new Player("Alina", PlayerColor.RED),
                new Player("Daria", PlayerColor.GREEN));

        Board board = game.getBoard();

        assertTrue(board.getLegalMoves(game, roll(5)).isEmpty());

        List<Move> moves = board.getLegalMoves(game, roll(6));

        assertEquals(4, moves.size());
        assertTrue(moves.stream().allMatch(Move::isCastleExit));
        assertTrue(moves.stream()
                .allMatch(move -> move.getDestinationIndex() == 0));
    }

    @Test
    void blockAllowsPartialMovementWhenNoFullMoveExists() {
        Player red = new Player("Alina", PlayerColor.RED);
        Player green = new Player("Daria", PlayerColor.GREEN);
        Game game = createGame(red, green);

        // RED's piece is at route index 10.
        red.getPieces().get(0).moveTo(10);

        // GREEN's start square is physical square 13.
        // Two GREEN pieces form a block there.
        green.getPieces().get(0).moveTo(0);
        green.getPieces().get(1).moveTo(0);

        List<Move> moves =
                game.getBoard().getLegalMoves(game, roll(4));

        assertEquals(1, moves.size());
        assertEquals(12, moves.get(0).getDestinationIndex());
        assertTrue(moves.get(0).isPartial());
    }

    @Test
    void fullMoveHasPriorityOverPartialMove() {
        Player red = new Player("Alina", PlayerColor.RED);
        Player green = new Player("Daria", PlayerColor.GREEN);
        Game game = createGame(red, green);

        Piece blockedPiece = red.getPieces().get(0);
        Piece freePiece = red.getPieces().get(1);

        blockedPiece.moveTo(10);
        freePiece.moveTo(20);

        green.getPieces().get(0).moveTo(0);
        green.getPieces().get(1).moveTo(0);

        List<Move> moves =
                game.getBoard().getLegalMoves(game, roll(4));

        assertEquals(1, moves.size());
        assertSame(freePiece, moves.get(0).getPiece());
        assertFalse(moves.get(0).isPartial());
    }

    @Test
    void homeRequiresExactStepsAndFinishedPieceCannotMove() {
        Player red = new Player("Alina", PlayerColor.RED);
        Player green = new Player("Daria", PlayerColor.GREEN);
        Game game = createGame(red, green);
        Board board = game.getBoard();

        Piece piece = red.getPieces().get(0);
        int finalIndex = board.getRoute(PlayerColor.RED).size() - 1;

        piece.moveTo(finalIndex - 2);

        // Three steps would overshoot home.
        assertTrue(board.getLegalMoves(game, roll(3)).isEmpty());

        // Exactly two steps reaches home.
        List<Move> moves = board.getLegalMoves(game, roll(2));

        assertEquals(1, moves.size());
        assertEquals(finalIndex, moves.get(0).getDestinationIndex());

        board.applyMove(game, moves.get(0));

        assertTrue(piece.isFinished(board, PlayerColor.RED));
        assertTrue(board.getLegalMoves(game, roll(2)).isEmpty());
    }
}
