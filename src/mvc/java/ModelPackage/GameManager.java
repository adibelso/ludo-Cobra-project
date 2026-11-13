package ModelPackage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Facade over the game: starts games, rolls dice, legal moves, executes moves, questions, surprises, end of game.
 *
 * <p>Owner: Daria &middot; first needed in iteration 1.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class GameManager {
    private Game activeGame;
    private List<Dice> dice;
    private Question pendingQuestion;
    private Piece pendingPiece;

    /**
     * Creates a game manager whose dice use their own random source.
     */
    public GameManager() {
        this(new Random());
    }

    /**
     * Creates a game manager whose dice use the given random source (allows deterministic tests).
     * Iteration 1 uses only the steps die S; Boost / UltraBoost dice are added in Iteration 2.
     *
     * @param random random source shared by the dice
     * @throws IllegalArgumentException if random is null
     */
    public GameManager(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("Random source is required");
        }
        this.dice = List.of(new Dice(DiceType.STEPS, GameRulesConfig.STEPS_DIE_SIDES, random));
    }

    /**
     * @return the running game, or null if no game was started
     */
    public Game getActiveGame() {
        return activeGame;
    }

    public Question getPendingQuestion() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<Piece> getSurpriseTargets() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Starts a new game (FR-SET-04): builds the board for the chosen difficulty and creates the
     * players in the order they were entered, each with four pieces in the castle; Player 1 starts
     * and the elapsed time is 0.
     *
     * @param settings validated setup choices
     * @return the new active game
     * @throws IllegalArgumentException if the settings are missing or invalid
     */
    public Game startGame(GameSetting settings) {
        if (settings == null || !settings.validate()) {
            throw new IllegalArgumentException("Invalid game settings");
        }
        DifficultyConfig config = DifficultyConfig.forDifficulty(settings.getDifficulty());
        Board board = new BoardFactory().createBoard(config);
        List<Player> players = new ArrayList<>();
        for (Map.Entry<PlayerColor, String> entry : settings.getPlayerNamesByColor().entrySet()) {
            players.add(new Player(entry.getValue(), entry.getKey()));
        }
        activeGame = new Game(config, board, players);
        pendingQuestion = null;
        pendingPiece = null;
        return activeGame;
    }

    /**
     * Rolls the steps die for the current player (SRS FR-TRN-02, FR-TRN-04 to FR-TRN-06).
     * The third S = 6 in a row is cancelled and the turn passes. If no legal move exists the
     * turn step ends at once (same player rolls again after S = 6, otherwise the turn passes);
     * else the game waits for the player's move.
     *
     * @return the roll that was made
     * @throws IllegalStateException if no game is active or the turn is not waiting for a roll
     */
    public DiceRoll rollDice() {
        Game game = requireTurnStatus(TurnStatus.AWAITING_ROLL);
        DiceRoll roll = new DiceRoll(getStepsDie().roll(), null, RollType.NORMAL);
        if (!game.registerRoll(roll)) {
            return roll;
        }
        if (getLegalMoves().isEmpty()) {
            nextTurn();
        } else {
            game.setTurnStatus(TurnStatus.AWAITING_MOVE);
        }
        return roll;
    }

    /**
     * Returns the legal moves for the current roll (SRS FR-TRN-04): each uses the full movement
     * value with one piece; the move list itself is built by the board.
     *
     * @return legal moves, empty if there is no game or no current roll
     */
    public List<Move> getLegalMoves() {
        if (activeGame == null || activeGame.getCurrentRoll() == null) {
            return List.of();
        }
        return activeGame.getBoard().getLegalMoves(activeGame, activeGame.getCurrentRoll());
    }

    /**
     * Executes the chosen move and completes the turn step (SRS FR-TRN-04, FR-TRN-05, FR-MOV-03,
     * FR-CAP-01, FR-END-01, FR-END-02): exactly one move per roll, with capture handled by the board.
     * If the player now has all pieces home they get the next finishing rank and the turn passes
     * (even after S = 6); if only one unfinished player remains the game is FINISHED. Otherwise the
     * same player rolls again only if S = 6. The timer is not stopped here.
     *
     * @param move a move from {@link #getLegalMoves()}
     * @throws IllegalArgumentException if move is null
     * @throws IllegalStateException    if no game is active or the turn is not waiting for a move
     */
    public void executeMove(Move move) {
        if (move == null) {
            throw new IllegalArgumentException("Move is required");
        }
        Game game = requireTurnStatus(TurnStatus.AWAITING_MOVE);
        game.setTurnStatus(TurnStatus.RESOLVING);
        game.getBoard().applyMove(game, move);
        Player player = game.getCurrentPlayer();
        if (player.hasFinished(game.getBoard())) {
            game.completePlayer(player);
            if (!checkGameEnd()) {
                game.advanceToNextPlayer();
            }
            return;
        }
        nextTurn();
    }

    public boolean answerQuestion(int answerIndex) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<String> getDisplayedAnswers() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void chooseSurpriseTarget(Piece target) {
        // TODO: implement
    }

    /**
     * Ends the current roll's step (SRS FR-TRN-01, FR-TRN-05): the same player rolls again if
     * the roll was S = 6; otherwise the turn passes to the next unfinished player. A capture or
     * reaching home never grants an extra roll.
     *
     * @throws IllegalStateException if no game is active
     */
    
    public void nextTurn() {
        if (activeGame == null || activeGame.getStatus() != GameStatus.ACTIVE) {
            throw new IllegalStateException("No active game");
        }

        activeGame.endTurnStep();
    }

    /**
     * Checks whether the game has ended (SRS FR-END-02): only one unfinished player remained,
     * who has received the last rank.
     *
     * @return true if the active game is FINISHED; false if it is still running or no game exists
     */
    public boolean checkGameEnd() {
        return activeGame != null && activeGame.isFinished();
    }

    public GameRecord finishGame() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Leaves the active game after the player confirmed (SRS FR-NAV-04). The game is marked
     * ABANDONED and is no longer active, so it can never be saved to history.
     */
    public void abandonGame() {
        if (activeGame != null) {
            activeGame.abandon();
        }
        activeGame = null;
        pendingQuestion = null;
        pendingPiece = null;
    }

    private Game requireTurnStatus(TurnStatus expected) {
        if (activeGame == null || activeGame.getStatus() != GameStatus.ACTIVE) {
            throw new IllegalStateException("No active game");
        }
        if (activeGame.getTurnStatus() != expected) {
            throw new IllegalStateException("Turn is " + activeGame.getTurnStatus() + ", expected " + expected);
        }
        return activeGame;
    }

    private Dice getStepsDie() {
        for (Dice die : dice) {
            if (die.getType() == DiceType.STEPS) {
                return die;
            }
        }
        throw new IllegalStateException("No steps die configured");
    }

    private void handleLanding(Piece piece) {
        // TODO: implement
    }

    private void applySurprise(SurpriseType type, Piece piece) {
        // TODO: implement
    }

    private void resolveSpecialLanding(Piece piece) {
        // TODO: implement
    }
}
