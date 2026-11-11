package Model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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

    /**
     * Creates a new game in its initial state (FR-SET-04): elapsed time 0, first entered player to roll.
     *
     * @param config  difficulty parameters
     * @param board   the generated board
     * @param players players in turn order (order in which they were entered)
     */
    public Game(DifficultyConfig config, Board board, List<Player> players) {
        if (players == null || players.isEmpty()) {
            throw new IllegalArgumentException("A game needs at least one player");
        }
        this.gameId = UUID.randomUUID().toString();
        this.config = config;
        this.board = board;
        this.players = List.copyOf(players);
        this.questionDeck = null; // questions start in Iteration 2
        this.currentPlayerIndex = 0;
        this.consecutiveSixes = 0;
        this.pendingExtraRoll = false;
        this.currentRoll = null;
        this.turnStatus = TurnStatus.AWAITING_ROLL;
        this.status = GameStatus.ACTIVE;
        this.elapsedSeconds = 0;
        this.finishingOrder = new ArrayList<>();
    }

    /**
     * @return the player whose turn it is
     */
    public Player getCurrentPlayer() {
        return players.get(currentPlayerIndex);
    }

    public DiceRoll getCurrentRoll() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * @return the board of this game
     */
    public Board getBoard() {
        return board;
    }

    /**
     * @return read-only list of players in turn order
     */
    public List<Player> getPlayers() {
        return players;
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

    /**
     * @return the difficulty of this game
     */
    public Difficulty getDifficulty() {
        return config.getDifficulty();
    }

    /**
     * @return the current step of the turn
     */
    public TurnStatus getTurnStatus() {
        return turnStatus;
    }

    /**
     * @return the lifecycle status of the game
     */
    public GameStatus getStatus() {
        return status;
    }

    public void tick() {
        // TODO: implement
    }

    public String getElapsedTime() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
