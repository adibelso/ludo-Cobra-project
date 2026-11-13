package ModelPackage;

/**
 * Ordinary unprotected square.
 *
 * <p>Owner: Alina &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class RegularSquare extends Square {
    /**
     * Creates a regular square.
     *
     * @param id     unique square id on the board
     * @param row    grid row
     * @param column grid column
     */
    public RegularSquare(int id, int row, int column) {
        super(id, row, column);
    }

    /**
     * Capture protection of this square (SRS FR-CAP-02): regular squares are not protected.
     *
     * @return false
     */
    @Override
    public boolean isProtected() {
        return false;
    }
}
