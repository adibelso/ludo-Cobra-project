
package ModelPackage;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class BoardEdgeCasesTest {

    private Game createGame(Player red, Player green) {
        DifficultyConfig config =
                DifficultyConfig.forDifficulty(Difficulty.EASY);

        Board board = new BoardFactory(new Random(42))
                .createBoard(config);

        return new Game(config, board, List.of(red, green));
    }

    @Test
    void opponentBlockOnStartPreventsCastleExit() {
        Player red = new Player("Alina", PlayerColor.RED);
        Player green = new Player("Daria", PlayerColor.GREEN);

        Game game = createGame(red, green);
        Board board = game.getBoard();

        // Find RED's start square on GREEN's route.
        int redStartId = board.getRoute(PlayerColor.RED).get(0);
        int greenIndex = board.getRoute(PlayerColor.GREEN)
                .indexOf(redStartId);

        assertTrue(greenIndex >= 0);

        // Two GREEN pieces block RED's start square.
        green.getPieces().get(0).moveTo(greenIndex);
        green.getPieces().get(1).moveTo(greenIndex);

        DiceRoll roll = new DiceRoll(6, null, RollType.NORMAL);

        // RED cannot leave the castle even with a 6.
        assertTrue(board.getLegalMoves(game, roll).isEmpty());
    }

    @Test
    void adjacentOpponentBlockPreventsMovement() {
        Player red = new Player("Alina", PlayerColor.RED);
        Player green = new Player("Daria", PlayerColor.GREEN);

        Game game = createGame(red, green);
        Board board = game.getBoard();

        // Find GREEN's start square on RED's route.
        int greenStartId = board.getRoute(PlayerColor.GREEN).get(0);
        int redIndex = board.getRoute(PlayerColor.RED)
                .indexOf(greenStartId);

        assertTrue(redIndex > 0);

        // RED is immediately before GREEN's block.
        red.getPieces().get(0).moveTo(redIndex - 1);

        green.getPieces().get(0).moveTo(0);
        green.getPieces().get(1).moveTo(0);

        DiceRoll roll = new DiceRoll(4, null, RollType.NORMAL);

        // No legal step is possible.
        assertTrue(board.getLegalMoves(game, roll).isEmpty());
    }

    @Test
    void homePathUsesStepsEvenWhenBoostGivesZeroMovement() {
        Player red = new Player("Alina", PlayerColor.RED);
        Player green = new Player("Daria", PlayerColor.GREEN);

        Game game = createGame(red, green);
        Board board = game.getBoard();

        int finalIndex =
                board.getRoute(PlayerColor.RED).size() - 1;

        Piece piece = red.getPieces().get(0);
        piece.moveTo(finalIndex - 3);

        // S = 2, N = 1, therefore M = 0.
        DiceRoll roll = new DiceRoll(2, 1, RollType.NORMAL);

        assertEquals(0, roll.getMovementValue());

        List<Move> moves = board.getLegalMoves(game, roll);

        // A piece in the home path moves by S, not M.
        assertEquals(1, moves.size());
        assertSame(piece, moves.get(0).getPiece());
        assertEquals(finalIndex - 1,
                     moves.get(0).getDestinationIndex());
    }


    /**
     * FR-CAP-05: a piece already occupying a protected square
     * may leave after an opponent forms a double block there.
     */
    @Test
    void opponentAlreadyOnProtectedSquareCanLeaveBlock() {
        Player red = new Player("Alina", PlayerColor.RED);
        Player green = new Player("Daria", PlayerColor.GREEN);

        Game game = createGame(red, green);
        Board board = game.getBoard();

        int greenStartId = board.getRoute(PlayerColor.GREEN).get(0);
        int redIndex = board.getRoute(PlayerColor.RED)
                .indexOf(greenStartId);

        assertTrue(redIndex >= 0);
        assertTrue(board.getSquare(greenStartId).isProtected());

        Piece redPiece = red.getPieces().get(0);
        Piece greenFirst = green.getPieces().get(0);
        Piece greenSecond = green.getPieces().get(1);

        // RED already occupies GREEN's protected start square.
        redPiece.moveTo(redIndex);
        greenFirst.moveTo(0);

        // GREEN brings another piece out, forming a double block.
        game.advanceToNextPlayer();

        Move exit = board.getLegalMoves(
                game, new DiceRoll(6, null, RollType.NORMAL))
                .stream()
                .filter(move -> move.getPiece() == greenSecond)
                .findFirst()
                .orElseThrow();

        assertTrue(exit.isCastleExit());
        board.applyMove(game, exit);

        assertEquals(redIndex, redPiece.getPathIndex());
        assertEquals(0, greenFirst.getPathIndex());
        assertEquals(0, greenSecond.getPathIndex());

        // RED must still be allowed to leave the blocked square.
        game.advanceToNextPlayer();

        Move leave = board.getLegalMoves(
                game, new DiceRoll(3, null, RollType.NORMAL))
                .stream()
                .filter(move -> move.getPiece() == redPiece)
                .findFirst()
                .orElseThrow();

        assertFalse(leave.isPartial());
        assertEquals(redIndex + 3, leave.getDestinationIndex());

        board.applyMove(game, leave);

        assertEquals(redIndex + 3, redPiece.getPathIndex());
        assertEquals(0, greenFirst.getPathIndex());
        assertEquals(0, greenSecond.getPathIndex());
    }

}
