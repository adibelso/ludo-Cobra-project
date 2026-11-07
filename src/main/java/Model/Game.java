package Model;

import java.util.List;

/**
 * State of one running game: players, board, current roll, turn status, timer and finishing order.
 *
 * <p>Owner: Daria &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class Game {
    private String gameId;
    private DifficultyConfig config;
    private Board board;
    private List<Player> players;
    private QuestionDeck questionDeck;
    private int currentPlayerIndex;
    private int consecutiveSixes;
    private boolean pendingExtraRoll;
    private DiceRoll currentRoll;
    private TurnStatus turnStatus;
    private GameStatus status;
    private long elapsedSeconds;
    private List<Player> finishingOrder;

    public Player getCurrentPlayer() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public DiceRoll getCurrentRoll() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Board getBoard() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<Player> getPlayers() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void advanceToNextPlayer() {
        // TODO: implement
    }

    public void completePlayer(Player player) {
        // TODO: implement
    }

    public boolean isFinished() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<Player> getFinishingOrder() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Difficulty getDifficulty() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public TurnStatus getTurnStatus() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public GameStatus getStatus() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void tick() {
        // TODO: implement
    }

    public String getElapsedTime() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
