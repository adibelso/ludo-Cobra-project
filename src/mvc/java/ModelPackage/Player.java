package ModelPackage;

import java.util.ArrayList;
import java.util.Collections;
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

    /**
     * Creates a player with {@link GameRulesConfig#PIECES_PER_PLAYER} pieces, all in the castle (FR-SET-04).
     *
     * @param name  player name
     * @param color player colour
     */
    public Player(String name, PlayerColor color) {
        this.name = name;
        this.color = color;
        List<Piece> created = new ArrayList<>();
        for (int number = 1; number <= GameRulesConfig.PIECES_PER_PLAYER; number++) {
            created.add(new Piece(number));
        }
        this.pieces = Collections.unmodifiableList(created);
        this.skipNextTurn = false;
    }

    /**
     * @return the player name
     */
    public String getName() {
        return name;
    }

    /**
     * @return the player colour
     */
    public PlayerColor getColor() {
        return color;
    }

    /**
     * @return read-only list of the player's pieces
     */
    public List<Piece> getPieces() {
        return pieces;
    }

    /**
     * @return the pieces that are currently in the castle
     */
    public List<Piece> getPiecesInCastle() {
        List<Piece> inCastle = new ArrayList<>();
        for (Piece piece : pieces) {
            if (piece.isInCastle()) {
                inCastle.add(piece);
            }
        }
        return inCastle;
    }

    /**
     * A player has finished when all of their pieces reached the final home square (SRS FR-END-01).
     *
     * @param board the game board
     * @return true if every piece is finished
     */
    public boolean hasFinished(Board board) {
        for (Piece piece : pieces) {
            if (!piece.isFinished(board, color)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Marks that this player loses their next turn (lose-next-turn surprise, SRS FR-SUR-04).
     */
    public void markSkipNextTurn() {
        skipNextTurn = true;
    }

    /**
     * Uses up a lost turn (SRS FR-SUR-04): called when the turn would pass to this player.
     *
     * @return true if the player had to lose this turn (the mark is then cleared); false otherwise
     */
    public boolean consumeSkippedTurn() {
        boolean skipped = skipNextTurn;
        skipNextTurn = false;
        return skipped;
    }

    /**
     * @return true if this player will lose their next turn (shown to the players, SRS FR-SUR-04)
     */
    public boolean isSkippingNextTurn() {
        return skipNextTurn;
    }
}
