package Model;

import java.util.ArrayList;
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

    /**
     * Returns the next square a piece of this colour walks onto (SRS FR-MOV-03): start square,
     * shared track, the colour's own arrow, then its home column. Arrows of other colours are
     * ordinary squares on the route.
     *
     * @param color colour whose route is walked
     * @param index current route index ({@link Piece#CASTLE_INDEX} gives the start square)
     * @return the next square, or null if index is the final square of the route
     */
    public Square getNextSquare(PlayerColor color, int index) {
        int next = index + 1;
        if (index < Piece.CASTLE_INDEX || next >= getRoute(color).size()) {
            return null;
        }
        return getSquareAt(color, next);
    }

    /**
     * @param color colour whose route is checked
     * @param index route index
     * @return true if the index lies in that colour's home column (SRS FR-MOV-03)
     */
    public boolean isHomePath(PlayerColor color, int index) {
        int routeLength = getRoute(color).size();
        return index >= routeLength - config.getHomePathLength() && index < routeLength;
    }

    /**
     * Builds one candidate move per piece of the current player (SRS FR-MOV-03, FR-MOV-04):
     * home-path pieces move by S, shared-track pieces by M; the player chooses among all of them.
     *
     * @param game the running game
     * @param roll the current roll
     * @return all legal moves, possibly empty
     * @throws IllegalArgumentException if game or roll is null
     */
    public List<Move> getLegalMoves(Game game, DiceRoll roll) {
        if (game == null || roll == null) {
            throw new IllegalArgumentException("Game and roll are required");
        }
        Player player = game.getCurrentPlayer();
        List<Move> moves = new ArrayList<>();
        for (Piece piece : player.getPieces()) {
            Move move = buildCandidateMove(game, piece, player.getColor(), roll);
            if (move != null) {
                moves.add(move);
            }
        }
        return moves;
    }

    /**
     * Moves the piece to the move's destination (SRS FR-MOV-03). If it ends on an unprotected
     * square holding exactly one opponent piece, that piece returns to its castle (SRS FR-CAP-01).
     *
     * @param game the running game
     * @param move a move of the current player
     * @throws IllegalArgumentException if game or move is null, or the piece is not the current player's
     */
    public void applyMove(Game game, Move move) {
        if (game == null || move == null) {
            throw new IllegalArgumentException("Game and move are required");
        }
        Player player = game.getCurrentPlayer();
        Piece piece = move.getPiece();
        if (!player.getPieces().contains(piece)) {
            throw new IllegalArgumentException("Piece does not belong to the current player");
        }
        piece.moveTo(move.getDestinationIndex());
        captureOpponents(game, piece, player.getColor());
    }

    public boolean moveSpecial(Game game, Piece piece, PlayerColor color, int steps) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Returns a captured piece to its castle (SRS FR-CAP-01).
     *
     * @param piece the captured piece
     * @throws IllegalArgumentException if piece is null
     */
    public void sendToCastle(Piece piece) {
        if (piece == null) {
            throw new IllegalArgumentException("Piece is required");
        }
        piece.returnToCastle();
    }

    public void sendDirectHome(Game game, Piece piece, PlayerColor color) {
        // TODO: implement
    }

    private boolean isBlocked(Game game, Piece mover, PlayerColor color, int index) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** Captures a single opponent piece on the mover's square unless the square is protected (FR-CAP-01/02). */
    private void captureOpponents(Game game, Piece mover, PlayerColor color) {
        Square square = mover.getCurrentSquare(this, color);
        if (square == null || square.isProtected()) {
            return;
        }
        int squareId = squareIdAt(color, mover.getPathIndex());
        List<Piece> opponents = new ArrayList<>();
        for (Player other : game.getPlayers()) {
            if (other.getColor() == color) {
                continue;
            }
            for (Piece piece : other.getPieces()) {
                if (!piece.isInCastle() && squareIdAt(other.getColor(), piece.getPathIndex()) == squareId) {
                    opponents.add(piece);
                }
            }
        }
        if (opponents.size() == 1) {
            sendToCastle(opponents.get(0));
        }
    }

    /** Candidate move of one piece for this roll, or null if the piece cannot move (FR-MOV-03/04). */
    private Move buildCandidateMove(Game game, Piece piece, PlayerColor color, DiceRoll roll) {
        if (piece.isInCastle()) {
            return castleExitMove(game, piece, color, roll);
        }
        if (isExcludedAsFinished(piece, color)) {
            return null;
        }
        int fromIndex = piece.getPathIndex();
        int steps = isHomePath(color, fromIndex) ? roll.getStepsResult() : roll.getMovementValue();
        Integer targetIndex = fromIndex + steps;
        if (targetIndex > getRoute(color).size() - 1) {
            targetIndex = resolveHomeEntry(color, fromIndex, targetIndex);
            if (targetIndex == null) {
                return null;
            }
        }
        Integer reachedIndex = resolveBlocks(game, piece, color, fromIndex, targetIndex);
        if (reachedIndex == null || reachedIndex <= fromIndex) {
            return null;
        }
        return new Move(piece, fromIndex, reachedIndex, buildPath(color, fromIndex, reachedIndex),
                false, reachedIndex < targetIndex);
    }

    /** Squares walked from fromIndex (exclusive) to toIndex (inclusive) along the colour's route. */
    private List<Square> buildPath(PlayerColor color, int fromIndex, int toIndex) {
        List<Square> path = new ArrayList<>();
        for (int index = fromIndex; index < toIndex; index++) {
            path.add(getNextSquare(color, index));
        }
        return path;
    }

    /** Board square id at a route index of a colour. */
    private int squareIdAt(PlayerColor color, int index) {
        return getRoute(color).get(index);
    }

    /** Move that takes a piece out of its castle, or null if not allowed. */
    private Move castleExitMove(Game game, Piece piece, PlayerColor color, DiceRoll roll) {
        // TODO Alina (FR-MOV-01): castle exit rule.
        throw new UnsupportedOperationException("FR-MOV-01 not implemented yet (Alina)");
    }

    /** True if the piece is finished and must not be offered a move. */
    private boolean isExcludedAsFinished(Piece piece, PlayerColor color) {
        // TODO Alina (FR-MOV-06): finished pieces.
        throw new UnsupportedOperationException("FR-MOV-06 not implemented yet (Alina)");
    }

    /** Called when the target passes the final home square: returns the allowed target index, or null if no move. */
    private Integer resolveHomeEntry(PlayerColor color, int fromIndex, int targetIndex) {
        // TODO Alina (FR-MOV-05): exact home entry.
        throw new UnsupportedOperationException("FR-MOV-05 not implemented yet (Alina)");
    }

    /** Returns the furthest reachable index up to targetIndex (smaller = partial move), or null if blocked. */
    private Integer resolveBlocks(Game game, Piece piece, PlayerColor color, int fromIndex, int targetIndex) {
        // TODO Alina (FR-CAP-03-06, FR-CAP-09): blocks and partial moves (may use isBlocked).
        throw new UnsupportedOperationException("FR-CAP-03-06/09 not implemented yet (Alina)");
    }
}
