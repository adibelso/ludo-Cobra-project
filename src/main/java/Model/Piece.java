package Model;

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

    /**
     * @return index on the owner's route, or {@link #CASTLE_INDEX} when in the castle
     */
    public int getPathIndex() {
        return pathIndex;
    }

    /**
     * @return true if the piece is in its castle
     */
    public boolean isInCastle() {
        return pathIndex == CASTLE_INDEX;
    }

    public boolean isFinished(Board board, PlayerColor color) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Square getCurrentSquare(Board board, PlayerColor color) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void moveTo(int index) {
        // TODO: implement
    }

    public void returnToCastle() {
        // TODO: implement
    }

    public PieceStatus getStatus(Board board, PlayerColor color) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
