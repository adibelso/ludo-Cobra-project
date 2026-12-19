package ModelPackage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiConsumer;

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
    private BiConsumer<Game, Piece> captureListener = (game, piece) -> { };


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

    /**
     * Registers a callback that runs after an opponent's piece is captured.
     *
     * @param captureListener the callback receiving the game and the captured piece
     */
    void setCaptureListener(BiConsumer<Game, Piece> captureListener) {
        this.captureListener = captureListener;
    }

    
    /**
     * Returns a square by its unique ID.
     *
     * @param id square identifier
     * @return square with this ID, or null if absent
     */
    public Square getSquare(int id) {
        return squaresById.get(id);
    }

    /**
     * Returns all squares on the board.
     *
     * @return immutable snapshot of the board cells
     */
    public List<Square> getAllSquares() {
        return List.copyOf(squaresById.values());
    }

    /**
     * Returns the ordered route for a player colour.
     *
     * @param color player colour identifying the route or castle
     * @return ordered square IDs ending in the player's home lane
     */
    public List<Integer> getRoute(PlayerColor color) {
        List<Integer> route = routes.get(color);

        if (route == null) {
            throw new IllegalArgumentException(
                    "No route found for colour: " + color);
        }

        return List.copyOf(route);
    }

    /**
     * Returns the square at a specific position on a player's route.
     *
     * @param color player colour identifying the route or castle
     * @param index zero-based route position
     * @return square at the route position, or null outside the route
     */
    public Square getSquareAt(PlayerColor color, int index) {
        List<Integer> route = getRoute(color);

        if (index < 0 || index >= route.size()) {
            return null;
        }

        int squareId = route.get(index);
        return getSquare(squareId);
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
     * Tests whether a route position belongs to the private home lane.
     *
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
            throw new IllegalArgumentException(
                    "Game and roll are required");
        }

        Player player = game.getCurrentPlayer();
        List<Move> moves = new ArrayList<>();

        boolean fullMoveExists = false;

        for (Piece piece : player.getPieces()) {

            Move move = buildCandidateMove(
                    game, piece, player.getColor(), roll);

            if (move != null) {
                moves.add(move);

                if (!move.isPartial()) {
                    fullMoveExists = true;
                }
            }
        }

        // Full legal moves take priority over partial moves.
        if (fullMoveExists) {
            moves.removeIf(Move::isPartial);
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

    /**
     * Moves a piece because of a question or a surprise (SRS FR-MOV-05, FR-MOV-07, FR-CAP-01,
     * FR-CAP-07). Positive steps move forward, negative steps move backward along the piece's route.
     * <ul>
     *   <li>The movement stops immediately before an opponent's double block and the remaining
     *       steps are discarded; if the block is adjacent the piece stays where it is.</li>
     *   <li>Forward movement that would overshoot the final home square leaves the piece in place.</li>
     *   <li>Backward movement stops on the start square if more steps remain (never into the
     *       castle); a piece in its home column is never moved backward.</li>
     *   <li>If the piece ends on an unprotected square holding exactly one opponent piece, that
     *       piece is captured.</li>
     * </ul>
     * Pieces in the castle and finished pieces do not move.
     *
     * @param game  the running game
     * @param piece the piece to move (it may belong to any player)
     * @param color colour of the piece's owner
     * @param steps squares to move: positive forward, negative backward
     * @return true if the piece moved at least one square
     * @throws IllegalArgumentException if game, piece or color is null
     */
    public boolean moveSpecial(Game game, Piece piece, PlayerColor color, int steps) {
        if (game == null || piece == null || color == null) {
            throw new IllegalArgumentException("Game, piece and colour are required");
        }
        if (steps == 0 || piece.isInCastle() || piece.isFinished(this, color)) {
            return false;
        }
        int fromIndex = piece.getPathIndex();
        int reachedIndex = specialTarget(game, piece, color, steps);
        if (reachedIndex == fromIndex) {
            return false;
        }
        piece.moveTo(reachedIndex);
        captureOpponents(game, piece, color);
        return true;
    }

    /**
     * Checks, without moving anything, whether {@link #moveSpecial} would move the piece at least
     * one square (used to find the pieces an opponent setback may target, SRS FR-SUR-02).
     *
     * @param game  the running game
     * @param piece the piece to check
     * @param color colour of the piece's owner
     * @param steps squares to move: positive forward, negative backward
     * @return true if the piece would move
     * @throws IllegalArgumentException if game, piece or color is null
     */
    public boolean canMoveSpecial(Game game, Piece piece, PlayerColor color, int steps) {
        if (game == null || piece == null || color == null) {
            throw new IllegalArgumentException("Game, piece and colour are required");
        }
        if (steps == 0 || piece.isInCastle() || piece.isFinished(this, color)) {
            return false;
        }
        return specialTarget(game, piece, color, steps) != piece.getPathIndex();
    }

    /**
     * Route index a special movement would reach (the current index if the piece stays).
     *
     * @param game game whose current state is being processed
     * @param piece piece affected by the action
     * @param color player colour identifying the route or castle
     * @param steps requested movement in route cells
     * @return destination index after special movement limits
     */
    private int specialTarget(Game game, Piece piece, PlayerColor color, int steps) {
        int fromIndex = piece.getPathIndex();
        return steps > 0
                ? specialForwardTarget(game, piece, color, fromIndex, steps)
                : specialBackwardTarget(game, piece, color, fromIndex, -steps);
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

    /**
     * Moves a piece straight to its final home square (direct-home surprise, SRS FR-SUR-01,
     * FR-MOV-05, FR-CAP-07): blocks and the exact-count rule are ignored. The home square is
     * protected, so nothing is captured. A piece in the castle is not moved.
     *
     * @param game  the running game
     * @param piece the piece that goes home
     * @param color colour of the piece's owner
     * @throws IllegalArgumentException if game, piece or color is null
     */
    public void sendDirectHome(Game game, Piece piece, PlayerColor color) {
        if (game == null || piece == null || color == null) {
            throw new IllegalArgumentException("Game, piece and colour are required");
        }
        if (piece.isInCastle()) {
            return;
        }
        piece.moveTo(getRoute(color).size() - 1);
    }

    /**
     * Forward target of a special movement (SRS FR-MOV-05, FR-CAP-07): the piece stays if the
     * movement would overshoot home, and stops before the first opponent block on the way.
     *
     * @param game game whose current state is being processed
     * @param piece piece affected by the action
     * @param color player colour identifying the route or castle
     * @param fromIndex starting index along the owner's route
     * @param steps requested movement in route cells
     * @return reachable forward index, possibly the original position
     */
    private int specialForwardTarget(Game game, Piece piece, PlayerColor color, int fromIndex, int steps) {
        int targetIndex = fromIndex + steps;
        if (targetIndex > getRoute(color).size() - 1) {
            return fromIndex;
        }
        for (int index = fromIndex + 1; index <= targetIndex; index++) {
            if (isBlocked(game, piece, color, index)) {
                return index - 1;
            }
        }
        return targetIndex;
    }

    /**
     * Backward target of a special movement (SRS FR-MOV-07, FR-CAP-07): a piece in the home column
     * stays; otherwise it walks back, stops on its start square at the latest, and stops before
     * the first opponent block behind it.
     *
     * @param game game whose current state is being processed
     * @param piece piece affected by the action
     * @param color player colour identifying the route or castle
     * @param fromIndex starting index along the owner's route
     * @param steps requested movement in route cells
     * @return reachable reverse index, possibly the original position
     */
    private int specialBackwardTarget(Game game, Piece piece, PlayerColor color, int fromIndex, int steps) {
        if (isHomePath(color, fromIndex)) {
            return fromIndex;
        }
        int targetIndex = Math.max(0, fromIndex - steps);
        for (int index = fromIndex - 1; index >= targetIndex; index--) {
            if (isBlocked(game, piece, color, index)) {
                return index + 1;
            }
        }
        return targetIndex;
    }

    
    /**
     * Checks the mover's route index for a blockade belonging to another colour.
     *
     * @param game game whose current state is being processed
     * @param mover piece whose path is being checked
     * @param color player colour identifying the route or castle
     * @param index zero-based route position
     * @return true if an opposing block prevents entry
     */
    private boolean isBlocked(
            Game game, Piece mover, PlayerColor color, int index) {

        Square target = getSquareAt(color, index);

        if (target == null) {
            return false;
        }

        for (Player opponent : game.getPlayers()) {
            if (opponent.getColor() == color) {
                continue;
            }

            int count = 0;

            for (Piece piece : opponent.getPieces()) {
                if (piece.isInCastle()
                        || piece.isFinished(this, opponent.getColor())) {
                    continue;
                }

                Square occupied = getSquareAt(
                        opponent.getColor(), piece.getPathIndex());

                if (occupied != null
                        && occupied.getId() == target.getId()) {
                    count++;
                }

                if (count >= 2) {
                    return true;
                }
            }
        }

        return false;
    }


    /**
     * Captures a single opponent piece on the mover's square unless the square is protected (FR-CAP-01/02).
     *
     * @param game game whose current state is being processed
     * @param mover piece whose path is being checked
     * @param color player colour identifying the route or castle
     */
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
            Piece capturedPiece = opponents.get(0);
            sendToCastle(capturedPiece);
            captureListener.accept(game, capturedPiece);
        }
    }

    /**
     * Candidate move of one piece for this roll, or null if the piece cannot move (FR-MOV-03/04).
     *
     * @param game game whose current state is being processed
     * @param piece piece affected by the action
     * @param color player colour identifying the route or castle
     * @param roll dice results for this action
     * @return candidate before full-move priority, or null if illegal
     */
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

    /**
     * Squares walked from fromIndex (exclusive) to toIndex (inclusive) along the colour's route.
     *
     * @param color player colour identifying the route or castle
     * @param fromIndex starting index along the owner's route
     * @param toIndex inclusive destination index
     * @return traversed squares excluding the origin and including the destination
     */
    private List<Square> buildPath(PlayerColor color, int fromIndex, int toIndex) {
        List<Square> path = new ArrayList<>();
        for (int index = fromIndex; index < toIndex; index++) {
            path.add(getNextSquare(color, index));
        }
        return path;
    }

    /**
     * Board square id at a route index of a colour.
     *
     * @param color player colour identifying the route or castle
     * @param index zero-based route position
     * @return board ID corresponding to the route position
     */
    private int squareIdAt(PlayerColor color, int index) {
        return getRoute(color).get(index);
    }

    /**
     * Move that takes a piece out of its castle, or null if not allowed.
     *
     * @param game game whose current state is being processed
     * @param piece piece affected by the action
     * @param color player colour identifying the route or castle
     * @param roll dice results for this action
     * @return move to start, or null if the piece cannot exit
     */
    private Move castleExitMove(
            Game game, Piece piece, PlayerColor color, DiceRoll roll) {

        // Only pieces in the castle can exit.
        if (!piece.isInCastle()) {
            return null;
        }

        // A 6 on the steps die is required.
        if (roll.getStepsResult() != 6) {
            return null;
        }

        // The piece enters its own start square.
        Square start = getSquareAt(color, 0);

        // Exit is forbidden if an opponent's double block is there.
        if (start == null || isBlocked(game, piece, color, 0)) {
            return null;
        }

        return new Move(
                piece,
                Piece.CASTLE_INDEX,
                0,
                List.of(start),
                true,
                false
        );
    }


    /**
     * True if the piece is finished and must not be offered a move.
     *
     * @param piece piece affected by the action
     * @param color player colour identifying the route or castle
     * @return true if the piece has already reached home
     */
    private boolean isExcludedAsFinished(
            Piece piece, PlayerColor color) {

        return piece.isFinished(this, color);
    }


    /**
     * Called when the target passes the final home square: returns the allowed target index, or null if no move.
     *
     * @param color player colour identifying the route or castle
     * @param fromIndex starting index along the owner's route
     * @param targetIndex proposed destination along the route
     * @return target index, or null when the move overshoots home
     */
    private Integer resolveHomeEntry(
            PlayerColor color,
            int fromIndex,
            int targetIndex) {

        int finalIndex = getRoute(color).size() - 1;

        if (targetIndex > finalIndex) {
            return null;
        }

        return targetIndex;
    }

    
    /**
     * Checks whether a move encounters an opponent's double block.
     * Returns the full destination if the path is clear,
     * the square before the block if partial movement is possible,
     * or null if the block is immediately adjacent.
     *
     * @param game game whose current state is being processed
     * @param piece piece affected by the action
     * @param color player colour identifying the route or castle
     * @param fromIndex starting index along the owner's route
     * @param targetIndex proposed destination along the route
     * @return reachable index, or null if no progress is possible
     */
    private Integer resolveBlocks(
            Game game, Piece piece, PlayerColor color,
            int fromIndex, int targetIndex) {

        if (targetIndex <= fromIndex) {
            return null;
        }

        for (int index = fromIndex + 1; index <= targetIndex; index++) {

            if (isBlocked(game, piece, color, index)) {

                // Cannot move if the block is immediately ahead.
                if (index == fromIndex + 1) {
                    return null;
                }

                // Stop immediately before the block.
                return index - 1;
            }
        }

        // No opponent block encountered.
        return targetIndex;
    }

}
