package Model;

import java.util.List;
import java.util.Map;

/**
 * Squares and per-colour routes; movement, blocking and capture on the board.
 *
 * <p>Owner: Alina &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class Board {
    private DifficultyConfig config;
    private Map<Integer, Square> squaresById;
    private Map<PlayerColor, List<Integer>> routes;

    public Square getSquare(int id) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<Square> getAllSquares() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<Integer> getRoute(PlayerColor color) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Square getSquareAt(PlayerColor color, int index) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Square getNextSquare(PlayerColor color, int index) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public boolean isHomePath(PlayerColor color, int index) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<Move> getLegalMoves(Game game, DiceRoll roll) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void applyMove(Game game, Move move) {
        // TODO: implement
    }

    public boolean moveSpecial(Game game, Piece piece, PlayerColor color, int steps) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void sendToCastle(Piece piece) {
        // TODO: implement
    }

    public void sendDirectHome(Game game, Piece piece, PlayerColor color) {
        // TODO: implement
    }

    private boolean isBlocked(Game game, Piece mover, PlayerColor color, int index) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    private void captureOpponents(Game game, Piece mover, PlayerColor color) {
        // TODO: implement
    }
}
