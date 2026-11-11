package Model;

/**
 * Arrow that leads its owner to the inner track / home column.
 *
 * <p>Owner: Alina &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class ArrowSquare extends Square {
    private PlayerColor ownerColor;

    /**
     * Creates the arrow square of one colour.
     *
     * @param id         unique square id on the board
     * @param row        grid row
     * @param column     grid column
     * @param ownerColor colour that owns this square
     */
    public ArrowSquare(int id, int row, int column, PlayerColor ownerColor) {
        super(id, row, column);
        this.ownerColor = ownerColor;
    }

    public PlayerColor getOwnerColor() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public boolean isProtected() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
