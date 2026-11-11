package Model;

/**
 * Square that triggers a random surprise (protected).
 *
 * <p>Owner: Alina &middot; first needed in iteration 2.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class SurpriseSquare extends Square {
    /**
     * Creates a surprise square.
     *
     * @param id     unique square id on the board
     * @param row    grid row
     * @param column grid column
     */
    public SurpriseSquare(int id, int row, int column) {
        super(id, row, column);
    }

    @Override
    public boolean isProtected() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
