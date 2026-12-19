package ModelPackage;

import java.util.List;

/**
 * One legal move offered to the current player.
 *
 * <p>Owner: Alina &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class Move {
    private Piece piece;
    private int fromIndex;
    private int destinationIndex;
    private List<Square> path;
    private boolean castleExit;
    private boolean partial;

    /**
     * Creates a move (used by {@link Board#getLegalMoves}).
     *
     * @param piece            the piece that moves
     * @param fromIndex        route index before the move ({@link Piece#CASTLE_INDEX} if in the castle)
     * @param destinationIndex route index after the move
     * @param path             squares walked, in order, ending at the destination
     * @param castleExit       true if the piece leaves its castle
     * @param partial          true if the move stops before the full value (blocked)
     */
    Move(Piece piece, int fromIndex, int destinationIndex, List<Square> path,
         boolean castleExit, boolean partial) {
        this.piece = piece;
        this.fromIndex = fromIndex;
        this.destinationIndex = destinationIndex;
        this.path = List.copyOf(path);
        this.castleExit = castleExit;
        this.partial = partial;
    }

    /** {@return piece that would move} */
    public Piece getPiece() {
        return piece;
    }

    /** {@return final position on the owner's route} */
    public int getDestinationIndex() {
        return destinationIndex;
    }

    /** {@return immutable ordered list of traversed squares} */
    public List<Square> getPath() {
        return path;
    }

    /** {@return true for a move from the castle to start} */
    public boolean isCastleExit() {
        return castleExit;
    }

    /** {@return true when a block shortens this move} */
    public boolean isPartial() {
        return partial;
    }
}
