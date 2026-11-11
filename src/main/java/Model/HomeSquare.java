package Model;

/**
 * Home-column square of one colour; the last one is the final home square.
 *
 * <p>Owner: Alina &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class HomeSquare extends Square {
    private PlayerColor ownerColor;
    private boolean finalSquare;

    /**
     * Creates a home-column square of one colour.
     *
     * @param id          unique square id on the board
     * @param row         grid row
     * @param column      grid column
     * @param ownerColor  colour that owns this home column
     * @param finalSquare true for the last (final home) square of the column
     */
    public HomeSquare(int id, int row, int column, PlayerColor ownerColor, boolean finalSquare) {
        super(id, row, column);
        this.ownerColor = ownerColor;
        this.finalSquare = finalSquare;
    }

    /**
     * Capture protection of this square (SRS FR-CAP-02): home-column squares are protected and admit only their owner's pieces.
     *
     * @return true
     */
    @Override
    public boolean isProtected() {
        return true;
    }

    public PlayerColor getOwnerColor() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public boolean isFinalSquare() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
