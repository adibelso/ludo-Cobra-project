package ModelPackage;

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
    private boolean pendingSurpriseRoll;
    private DiceRoll currentRoll;
    /** Current step of the turn (State pattern, see {@link TurnState}). */
    private TurnState turnState;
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
        this.questionDeck = null; // set by GameManager.startGame from the question bank
        this.currentPlayerIndex = 0;
        this.consecutiveSixes = 0;
        this.pendingExtraRoll = false;
        this.pendingSurpriseRoll = false;
        this.currentRoll = null;
        this.turnState = AwaitingRollState.INSTANCE;
        this.status = GameStatus.ACTIVE;
        this.elapsedSeconds = 0;
        this.finishingOrder = new ArrayList<>();
    }

    /** {@return the player whose turn it is} */
    public Player getCurrentPlayer() {
        return players.get(currentPlayerIndex);
    }

    /** {@return the last roll of the current turn, or null if nothing was rolled yet} */
    public DiceRoll getCurrentRoll() {
        return currentRoll;
    }

    /** {@return the board of this game} */
    public Board getBoard() {
        return board;
    }

    /** {@return read-only list of players in turn order} */
    public List<Player> getPlayers() {
        return players;
    }

    /**
     * Passes the turn to the next player in the fixed entry order, skipping players who have
     * finished (SRS FR-TRN-01) and players who lose this turn because of a surprise (SRS FR-SUR-04;
     * the lost turn is used up). Resets the consecutive-sixes counter and any pending extra roll,
     * and waits for the new player's roll.
     */
    public void advanceToNextPlayer() {
        consecutiveSixes = 0;
        pendingExtraRoll = false;
        pendingSurpriseRoll = false;
        currentRoll = null;
        turnState = AwaitingRollState.INSTANCE;
        // Two rounds: the first uses up every lost turn (SRS FR-SUR-04), including the current
        // player's own, so the second always finds an unfinished player (SRS FR-TRN-01, FR-END-01).
        for (int step = 1; step <= 2 * players.size(); step++) {
            int candidate = (currentPlayerIndex + step) % players.size();
            Player player = players.get(candidate);
            if (finishingOrder.contains(player)) {
                continue;
            }
            if (player.consumeSkippedTurn()) {
                continue;
            }
            currentPlayerIndex = candidate;
            return;
        }
    }

    /**
     * Records a new roll of the current player (SRS FR-TRN-05, FR-TRN-06).
     * S = 6 grants an extra roll after this roll is resolved; the third S = 6 in a row is
     * cancelled without any move and the turn passes immediately.
     *
     * @param roll the new roll
     * @return true if the roll is usable; false if it was cancelled and the turn already passed
     */
    boolean registerRoll(DiceRoll roll) {
        currentRoll = roll;
        if (roll.getRollType() == RollType.SURPRISE_EXTRA) {
            // SRS FR-SUR-03: the surprise roll neither counts toward nor resets the three-sixes
            // sequence; its own 6 still grants another roll, and an earlier 6 stays due.
            if (roll.isSix()) {
                pendingExtraRoll = true;
            }
            return true;
        }
        if (!roll.isSix()) {
            pendingExtraRoll = false;
            consecutiveSixes = 0; // a normal roll other than 6 ends the run of sixes (SRS FR-TRN-06)
            return true;
        }
        consecutiveSixes++;
        if (consecutiveSixes >= GameRulesConfig.MAX_CONSECUTIVE_SIXES) {
            advanceToNextPlayer();
            return false;
        }
        pendingExtraRoll = true;
        return true;
    }

    /**
     * Ends the current roll's step (SRS FR-TRN-04, FR-TRN-05): the same player rolls again if an
     * extra roll is due (S = 6, even without a legal move); otherwise the turn passes.
     */
    void endTurnStep() {
        if (pendingSurpriseRoll) {
            turnState = AwaitingRollState.INSTANCE;
        } else if (pendingExtraRoll) {
            pendingExtraRoll = false;
            turnState = AwaitingRollState.INSTANCE;
        } else {
            advanceToNextPlayer();
        }
    }

    /**
     * Grants the immediate extra roll of a surprise (SRS FR-SUR-01, FR-SUR-03): the current
     * player's next roll uses the steps and UltraBoost dice.
     */
    void grantSurpriseRoll() {
        pendingSurpriseRoll = true;
    }

    /**
     * Uses up the surprise extra roll, when it is rolled.
     *
     * @return true if the roll about to be made is the surprise extra roll
     */
    boolean takeSurpriseRoll() {
        boolean due = pendingSurpriseRoll;
        pendingSurpriseRoll = false;
        return due;
    }

    /**
     * {@return true if the current player's next roll is the surprise extra roll (steps + UltraBoost,
     *         SRS FR-SUR-03), so the screen can say so}
     */
    public boolean isSurpriseRollDue() {
        return pendingSurpriseRoll;
    }

    /**
     * Cancels an extra roll earned by a 6 (lose-next-turn surprise, SRS FR-SUR-04).
     */
    void cancelExtraRoll() {
        pendingExtraRoll = false;
    }

    /**
     * Identifies the player responsible for this piece, including during a setback.
     *
     * @param piece a piece of this game
     * @return the player who owns the piece, or null if no player of this game owns it
     */
    public Player getOwner(Piece piece) {
        for (Player player : players) {
            if (player.getPieces().contains(piece)) {
                return player;
            }
        }
        return null;
    }

    /** {@return the questions of this game (SRS FR-QST-05), or null if none were set} */
    QuestionDeck getQuestionDeck() {
        return questionDeck;
    }

    /**
     * Installs the game-wide question snapshot shared by all players.
     *
     * @param questionDeck the questions of this game, taken from the bank when the game starts
     */
    void setQuestionDeck(QuestionDeck questionDeck) {
        this.questionDeck = questionDeck;
    }

    /**
     * Changes the phase that determines which action is allowed next.
     *
     * @param turnState the new step of the current turn
     */
    void setTurnState(TurnState turnState) {
        this.turnState = turnState;
    }

    /** {@return the state object of the current step, which decides the allowed player action} */
    TurnState getTurnState() {
        return turnState;
    }

    /**
     * Records that a player brought all pieces home (SRS FR-END-01, FR-END-02): the player gets the
     * next finishing rank and is skipped in later turns. When only one unfinished player remains,
     * that player gets the last rank and the game is FINISHED. The timer is not stopped here.
     *
     * @param player the player who has just finished
     * @throws IllegalArgumentException if the player is not part of this game
     */
    public void completePlayer(Player player) {
        if (!players.contains(player)) {
            throw new IllegalArgumentException("Player is not part of this game");
        }
        if (!finishingOrder.contains(player)) {
            finishingOrder.add(player);
        }
        List<Player> unfinished = getUnfinishedPlayers();
        if (unfinished.size() <= 1) {
            finishingOrder.addAll(unfinished);
            status = GameStatus.FINISHED;
        }
    }

    /** {@return true if the game ended because only one unfinished player remained (SRS FR-END-02)} */
    public boolean isFinished() {
        return status == GameStatus.FINISHED;
    }

    /** {@return read-only finishing order; index 0 is rank 1 (SRS FR-END-01, FR-END-02)} */
    public List<Player> getFinishingOrder() {
        return List.copyOf(finishingOrder);
    }

    /**
     * Players who have not finished yet, in turn order.
     *
     * @return players still competing in turn order
     */
    private List<Player> getUnfinishedPlayers() {
        List<Player> unfinished = new ArrayList<>();
        for (Player player : players) {
            if (!finishingOrder.contains(player)) {
                unfinished.add(player);
            }
        }
        return unfinished;
    }

    /**
     * The existing ID used when creating a history record.
     *
     * @return unique identifier of this game
     */
    String getGameId() {
        return gameId;
    }

    /**
     * The timer value in seconds, frozen when the game is over.
     *
     * @return number of seconds on the game clock
     */
    long getElapsedSeconds() {
        return elapsedSeconds;
    }

    /** {@return the difficulty of this game} */
    public Difficulty getDifficulty() {
        return config.getDifficulty();
    }

    /** {@return the current step of the turn} */
    public TurnStatus getTurnStatus() {
        return turnState.getStatus();
    }

    /** {@return the lifecycle status of the game} */
    public GameStatus getStatus() {
        return status;
    }

    /**
     * Adds one second to the game time while the game is active (SRS FR-BRD-05).
     * A finished or abandoned game keeps its final time.
     */
    public void tick() {
        if (status == GameStatus.ACTIVE) {
            elapsedSeconds++;
        }
    }

    /** {@return elapsed game time as mm:ss; minutes keep counting past 59 (SRS FR-BRD-05)} */
    public String getElapsedTime() {
        return String.format("%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60);
    }

    /**
     * Ends an unfinished game without a result (SRS FR-NAV-04). A finished game is left unchanged.
     */
    public void abandon() {
        if (status == GameStatus.ACTIVE) {
            status = GameStatus.ABANDONED;
        }
    }
}
