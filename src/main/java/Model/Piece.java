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

    public int getPathIndex() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public boolean isInCastle() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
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
