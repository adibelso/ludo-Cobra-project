package ModelPackage;

/**
 * Protected safe square.
 *
 * <p>Owner: Alina &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class SafeSquare extends Square {
    /**
     * Creates a safe square.
     *
     * @param id     unique square id on the board
     * @param row    grid row
     * @param column grid column
     */
    public SafeSquare(int id, int row, int column) {
        super(id, row, column);
    }

    /**
     * Capture protection of this square (SRS FR-CAP-02): safe squares are protected.
     *
     * @return true
     */
    @Override
    public boolean isProtected() {
        return true;
    }
}
