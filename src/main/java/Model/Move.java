package Model;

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

    public Piece getPiece() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int getDestinationIndex() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<Square> getPath() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public boolean isCastleExit() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public boolean isPartial() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
