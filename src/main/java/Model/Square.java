package Model;

/**
 * Base class of every board square.
 *
 * <p>Owner: Alina &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public abstract class Square {
    private int id;
    private int row;
    private int column;

    /**
     * Creates a square at a fixed board position.
     *
     * @param id     unique square id on the board
     * @param row    grid row (0 = top)
     * @param column grid column (0 = left)
     */
    protected Square(int id, int row, int column) {
        this.id = id;
        this.row = row;
        this.column = column;
    }

    public int getId() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int getRow() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int getColumn() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public abstract boolean isProtected();
}
