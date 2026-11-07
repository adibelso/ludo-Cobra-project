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
