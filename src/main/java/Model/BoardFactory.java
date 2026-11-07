package Model;

import java.util.List;
import java.util.Map;

/**
 * Builds a board for a difficulty: fixed squares, routes and random special squares.
 *
 * <p>Owner: Alina &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class BoardFactory {
    public Board createBoard(DifficultyConfig config) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    private Map<Integer, Square> createFixedSquares(DifficultyConfig config) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    private Map<PlayerColor, List<Integer>> createRoutes(DifficultyConfig config) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    private void placeRandomSquares(Board board, DifficultyConfig config) {
        // TODO: implement
    }

    private boolean validateBoard(Board board) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
