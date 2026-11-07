package Model;

import java.util.List;

/**
 * A player: name, colour, four pieces and the lose-next-turn flag.
 *
 * <p>Owner: Daria &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class Player {
    private String name;
    private PlayerColor color;
    private List<Piece> pieces;
    private boolean skipNextTurn;

    public String getName() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public PlayerColor getColor() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<Piece> getPieces() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<Piece> getPiecesInCastle() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public boolean hasFinished(Board board) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void markSkipNextTurn() {
        // TODO: implement
    }

    public boolean consumeSkippedTurn() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
