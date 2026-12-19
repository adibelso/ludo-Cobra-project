package ModelPackage;

/**
 * A piece, located by pathIndex on its owner's route (-1 = castle).
 *
 * <p>Owner: Daria &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class Piece {
    private int number;
    private int pathIndex;

    /** pathIndex of a piece that is in its castle. */
    public static final int CASTLE_INDEX = -1;

    /**
     * Creates a piece in its castle (FR-SET-04).
     *
     * @param number piece number within its player, starting at 1
     */
    public Piece(int number) {
        this.number = number;
        this.pathIndex = CASTLE_INDEX;
    }

    /** {@return index on the owner's route, or {@link #CASTLE_INDEX} when in the castle} */
    public int getPathIndex() {
        return pathIndex;
    }

    /** {@return true if the piece is in its castle} */
    public boolean isInCastle() {
        return pathIndex == CASTLE_INDEX;
    }

    /**
     * A piece is finished when it stands on the final square of its route (SRS FR-END-01).
     *
     * @param board the game board
     * @param color the owner's colour
     * @return true if the piece reached its final home square
     */
    public boolean isFinished(Board board, PlayerColor color) {
        return pathIndex == board.getRoute(color).size() - 1;
    }

    /**
     * Resolves the piece's route index on the supplied board.
     *
     * @param board the game board
     * @param color the owner's colour
     * @return the square the piece stands on, or null if it is in the castle
     */
    public Square getCurrentSquare(Board board, PlayerColor color) {
        if (isInCastle()) {
            return null;
        }
        return board.getSquareAt(color, pathIndex);
    }

    /**
     * Places the piece on a route index (SRS FR-MOV-03).
     *
     * @param index new index on the owner's route
     * @throws IllegalArgumentException if index is below {@link #CASTLE_INDEX}
     */
    public void moveTo(int index) {
        if (index < CASTLE_INDEX) {
            throw new IllegalArgumentException("Invalid route index " + index);
        }
        this.pathIndex = index;
    }

    /**
     * Sends the piece back to its castle (captured, SRS FR-CAP-01).
     */
    public void returnToCastle() {
        this.pathIndex = CASTLE_INDEX;
    }

    /**
     * Derives where the piece is from its route index.
     *
     * @param board the game board
     * @param color the owner's colour
     * @return CASTLE, SHARED_TRACK, HOME_PATH or FINISHED
     */
    public PieceStatus getStatus(Board board, PlayerColor color) {
        if (isInCastle()) {
            return PieceStatus.CASTLE;
        }
        if (isFinished(board, color)) {
            return PieceStatus.FINISHED;
        }
        return board.isHomePath(color, pathIndex) ? PieceStatus.HOME_PATH : PieceStatus.SHARED_TRACK;
    }
}
