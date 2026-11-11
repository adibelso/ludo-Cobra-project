package Model;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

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

    /**
     * Creates a board from squares and per-colour routes (used by {@link BoardFactory}).
     *
     * @param config       difficulty parameters of this board
     * @param squaresById  all squares keyed by id
     * @param routes       ordered square ids each colour walks, from its start square to its final home square
     */
    public Board(DifficultyConfig config, Map<Integer, Square> squaresById,
                 Map<PlayerColor, List<Integer>> routes) {
        this.config = config;
        this.squaresById = new TreeMap<>(squaresById);
        Map<PlayerColor, List<Integer>> routesCopy = new EnumMap<>(PlayerColor.class);
        for (Map.Entry<PlayerColor, List<Integer>> entry : routes.entrySet()) {
            routesCopy.put(entry.getKey(), List.copyOf(entry.getValue()));
        }
        this.routes = Collections.unmodifiableMap(routesCopy);
    }

    /**
     * Replaces the square that has the same id (used by {@link BoardFactory} to place random squares).
     *
     * @param square the new square
     * @throws IllegalArgumentException if no square with that id exists
     */
    void replaceSquare(Square square) {
        if (!squaresById.containsKey(square.getId())) {
            throw new IllegalArgumentException("No square with id " + square.getId());
        }
        squaresById.put(square.getId(), square);
    }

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
