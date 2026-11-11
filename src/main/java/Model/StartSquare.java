package Model;

/**
 * Start square of one colour (protected).
 *
 * <p>Owner: Alina &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class StartSquare extends Square {
    private PlayerColor ownerColor;

    /**
     * Creates the start square of one colour.
     *
     * @param id         unique square id on the board
     * @param row        grid row
     * @param column     grid column
     * @param ownerColor colour that owns this square
     */
    public StartSquare(int id, int row, int column, PlayerColor ownerColor) {
        super(id, row, column);
        this.ownerColor = ownerColor;
    }

    public PlayerColor getOwnerColor() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Capture protection of this square (SRS FR-CAP-02): its owner's start square is protected.
     *
     * @return true
     */
    @Override
    public boolean isProtected() {
        return true;
    }
}
