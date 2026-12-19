package Controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import ModelPackage.DiceRoll;
import ModelPackage.Game;
import ModelPackage.GameEvent;
import ModelPackage.GameListener;
import ModelPackage.GameManager;
import ModelPackage.GameSetting;
import ModelPackage.GameStatus;
import ModelPackage.HomeSquare;
import ModelPackage.Move;
import ModelPackage.Piece;
import ModelPackage.Player;
import ModelPackage.SurpriseType;
import ModelPackage.TurnStatus;
import ViewPackage.GameView;
import ViewPackage.GameView.Feedback;
import ViewPackage.QuestionDialog;
import ViewPackage.SurpriseDialog;
import javafx.stage.Window;

/**
 * Connects the Iteration 1 game screen to the existing GameManager.
 * Rules and state changes remain in the Model. The view receives only moves
 * offered by the Model, and the Controller never advances a turn a second time.
 *
 * Create one Controller per game screen. Navigation owns leave confirmation;
 * timer lifecycle and final-screen navigation belong to the supplied callbacks.
 * All methods that touch the View must run on the JavaFX Application Thread.
 */
public final class GameController implements GameListener {
    private final GameManager manager;
    private final GameView view;
    private final Consumer<Game> onFinished;

    private Game game;
    private boolean acceptingActions;
    private boolean completionNotified;
    private boolean handlingAction;
    private boolean rolling;
    private Player pendingRoller;
    private final List<String> outcome = new ArrayList<>();
    private Feedback tone = Feedback.NORMAL;

    /**
     * Connects board actions and game events for one play session.
     *
     * @param manager coordinator for the game session
     * @param view play screen for this session
     * @param onRules opens the rules dialog
     * @param onLeaveRequested asks for confirmation before leaving
     * @param onFinished opens the results screen for the completed game
     */
    public GameController(
            GameManager manager,
            GameView view,
            Runnable onRules,
            Runnable onLeaveRequested,
            Consumer<Game> onFinished) {

        this.manager = Objects.requireNonNull(manager);
        this.view = Objects.requireNonNull(view);
        this.onFinished = Objects.requireNonNull(onFinished);
        Objects.requireNonNull(onRules);
        Objects.requireNonNull(onLeaveRequested);

        view.setOnRoll(this::rollDice);
        view.setOnNextPlayer(this::confirmNextPlayer);
        view.setOnMoveSelected(this::selectMove);
        view.setOnRules(onRules);
        view.setOnLeaveGame(onLeaveRequested);
    }

    /** {@return board screen managed by this controller} */
    public GameView getView() {
        return view;
    }

    /** {@return game associated with this controller} */
    public Game getGame() {
        return game;
    }

    /**
     * Uses Model validation and board creation. Unsupported difficulties remain
     * unsupported: the caller should present a suitable message before navigation.
     *
     * @param settings validated selections for the new game
     */
    public void startGame(GameSetting settings) {
        if (game != null) {
            throw new IllegalStateException("Create a new GameController for each new game.");
        }
        game = manager.startGame(Objects.requireNonNull(settings));
        acceptingActions = true;
        completionNotified = false;
        manager.addListener(this);
        view.updateTimer("00:00");
        refreshView();
        view.showMessage(game.getCurrentPlayer().getName() + " starts. Roll the dice.");
    }

    /** Handles a roll and updates the view for the resulting turn state. */
    public void rollDice() {
        if (!canAct(TurnStatus.AWAITING_ROLL) || handlingAction) {
            return;
        }

        // The model publishes DICE_ROLLED synchronously and may advance the turn.
        // Keep the original player visible until the single real result is revealed.
        rolling = true;
        try {
            Player roller = game.getCurrentPlayer();
            DiceRoll roll = manager.rollDice();
            view.animateRoll(() -> {
                rolling = false;
                if (!acceptingActions || manager.getActiveGame() != game) return;
                if (requiresConfirmation(game)) pendingRoller = roller;
                refreshView();
                view.showRoll(roll, roller.getName());
                Feedback feedback = pendingRoller != null
                        ? (roll.isSix() ? Feedback.PENALTY : Feedback.WARNING)
                        : game.getTurnStatus() == TurnStatus.AWAITING_MOVE ? Feedback.NORMAL : Feedback.SUCCESS;
                view.showMessage(rollMessage(game, roller, roll), feedback);
            });
        } catch (IllegalArgumentException | IllegalStateException exception) {
            rolling = false;
            reportActionFailure();
        }
    }

    /**
     * Called only after a resolved roll. The model clears the roll on turn pass,
     * even when skipped opponents bring the same player back. Extra rolls retain it.
     *
     * @param game game whose current state is being processed
     * @return true when play must wait for a Next Player acknowledgement
     */
    static boolean requiresConfirmation(Game game) {
        return game.getTurnStatus() == TurnStatus.AWAITING_ROLL && game.getCurrentRoll() == null;
    }

    /** Acknowledge the previous outcome without advancing the model a second time. */
    private void confirmNextPlayer() {
        if (pendingRoller == null || !acceptingActions || manager.getActiveGame() != game) return;
        pendingRoller = null;
        view.clearRoll();
        refreshView();
        view.showMessage(game.getCurrentPlayer().getName() + " can roll now.");
    }

    /**
     * Describe the actual dice and the resolved outcome, including a cancelled third six.
     *
     * @param game game whose current state is being processed
     * @param roller player who made the roll
     * @param roll dice results for this action
     * @return summary of the roll and available action
     */
    static String rollMessage(Game game, Player roller, DiceRoll roll) {
        String result = roller.getName() + " rolled S = " + roll.getStepsResult()
                + (roll.isSpecialRoll() ? ", N = " + roll.getSpecialResult() : "") + ". ";
        if (game.getTurnStatus() == TurnStatus.AWAITING_MOVE) {
            return result + "Choose a highlighted piece.";
        }
        if (requiresConfirmation(game) && roll.isSix()) {
            return result + "Third consecutive normal 6. This roll is cancelled. "
                    + game.getCurrentPlayer().getName() + " plays next.";
        }
        String message = result + "No legal move. " + noMoveReason(game, roller, roll);
        if (requiresConfirmation(game)) return message;
        return message + (roll.isSix() ? " The 6 earns another roll." : " An extra roll is still due.");
    }

    /**
     * Explain a rejected roll only after the model has ruled out all legal moves.
     *
     * @param game game whose current state is being processed
     * @param roller player who made the roll
     * @param roll dice results for this action
     * @return explanation of the movement restriction
     */
    private static String noMoveReason(Game game, Player roller, DiceRoll roll) {
        var board = game.getBoard();
        var color = roller.getColor();
        int finish = board.getRoute(color).size() - 1;
        boolean castle = false, zero = false, overshoot = false, blocked = false;
        for (Piece piece : roller.getPieces()) {
            if (piece.isFinished(board, color)) continue;
            if (piece.isInCastle()) {
                castle = true;
                continue;
            }
            int distance = board.isHomePath(color, piece.getPathIndex())
                    ? roll.getStepsResult() : roll.getMovementValue();
            if (distance == 0) zero = true;
            else if (piece.getPathIndex() + distance > finish) overshoot = true;
            else blocked = true;
        }
        List<String> reasons = new ArrayList<>();
        if (castle) reasons.add(roll.isSix() ? "A double block prevents castle exit."
                : "Pieces in the castle need a 6 to leave.");
        if (zero) reasons.add("Shared-route movement is zero.");
        if (overshoot) reasons.add("Reaching home needs an exact count.");
        if (blocked) reasons.add("A double block prevents movement.");
        return String.join(" ", reasons);
    }

    /**
     * Rechecks the requested move against the active turn before resolving its effects.
     *
     * @param requestedMove move selected on the board or in the sidebar
     */
    public void selectMove(Move requestedMove) {
        if (!canAct(TurnStatus.AWAITING_MOVE) || handlingAction) {
            return;
        }

        handlingAction = true;
        try {
            // A callback from an old rendering must not execute an obsolete move.
            // The Model creates new Move objects, so compare the represented move.
            Move currentMove = findCurrentMove(requestedMove);
            if (currentMove == null) {
                view.showMessage("Choose one of the currently highlighted pieces.");
                refreshView();
                return;
            }

            Player player = game.getCurrentPlayer();
            int pieceNumber = player.getPieces().indexOf(currentMove.getPiece()) + 1;
            int previousRankCount = game.getFinishingOrder().size();

            outcome.clear();
            outcome.add(diceMoveMessage(player.getName(), pieceNumber, currentMove));
            tone = currentMove.isPartial() ? Feedback.WARNING : Feedback.NORMAL;
            // Executes movement, capture, finishing and turn advancement in Model.
            manager.executeMove(currentMove);

            handleSquareEffects();

            if (game.getFinishingOrder().size() > previousRankCount
                    && player.hasFinished(game.getBoard())) {
                int rank = game.getFinishingOrder().indexOf(player) + 1;
                outcome.add(player.getName() + " finished in position " + rank + ".");
            }

            if (!game.isFinished() && game.getCurrentRoll() != null && !game.isSurpriseRollDue()) {
                outcome.add(player.getName() + " rolls again.");
                if (tone == Feedback.NORMAL) tone = Feedback.SUCCESS;
            }
            if (currentMove.getPiece().isFinished(game.getBoard(), player.getColor()) && tone == Feedback.NORMAL) {
                tone = Feedback.SUCCESS;
            }
            view.showMessage(String.join(" ", outcome), tone);

            if (game.isFinished()) {
                refreshView();
            }
        } catch (IllegalArgumentException | IllegalStateException exception) {
            reportActionFailure();
        } finally {
            handlingAction = false;
        }
    }

    /**
     * Use the original dice path even if a subsequent square effect has already moved the piece.
     *
     * @param playerName display name of the player who rolled
     * @param pieceNumber one-based piece number shown on the board
     * @param move move being resolved or displayed
     * @return description of the selected piece and its actual move
     */
    static String diceMoveMessage(String playerName, int pieceNumber, Move move) {
        String message = playerName + "'s piece " + pieceNumber + " moved";
        if (move.isCastleExit()) {
            return message + " out of the castle.";
        }
        int distance = move.getPath().size();
        String squares = distance == 1 ? " square" : " squares";
        String ending = move.isPartial() ? " before a block." : ".";
        if (move.getPath().get(distance - 1) instanceof HomeSquare home && home.isFinalSquare()) {
            ending = " to the finish.";
        }
        return message + " " + distance + squares + ending;
    }

    /**
     * Presents what the square reached by a move or an answer did (SRS FR-SUR-01, FR-QST-01,
     * FR-QST-04): each surprise in order, including any drawn after a target choice, then the question if
     * the turn waits for an answer. An answer can move the piece onto another special square, so
     * this runs again after each answer until the turn no longer waits for the player.
     */
    private void handleSquareEffects() {
        Window owner = view.getRoot().getScene().getWindow();
        while (true) {
            showPendingSurprises(owner);
            outcome.addAll(manager.pollNotices());
            if (game.isFinished() || game.getTurnStatus() != TurnStatus.AWAITING_ANSWER) {
                return;
            }
            askQuestion(owner);
        }
    }

    /**
     * Present queued effects, including any triggered by choosing a setback target.
     *
     * @param owner window that owns the dialog
     */
    private void showPendingSurprises(Window owner) {
        SurpriseType surprise;
        while ((surprise = manager.pollSurprise()) != null) {
            switch (surprise) {
                case LOSE_NEXT_TURN, RETURN_CASTLE, BACK_THREE -> tone = Feedback.PENALTY;
                case EXTRA_ROLL, DIRECT_HOME -> {
                    if (tone == Feedback.NORMAL) tone = Feedback.SUCCESS;
                }
                default -> { }
            }
            if (surprise == SurpriseType.OPPONENT_BACK && game.getTurnStatus() == TurnStatus.AWAITING_TARGET) {
                List<Player> opponents = game.getPlayers().stream()
                        .filter(player -> player != game.getCurrentPlayer())
                        .toList();

                SurpriseDialog.chooseTarget(owner, opponents, manager.getSurpriseTargets(), view::showTargetStep)
                        .ifPresent(target -> {
                            manager.chooseSurpriseTarget(target);
                            if (!game.isFinished()) {
                                refreshView();
                            }
                        });
            } else {
                SurpriseDialog.showEffect(owner, surprise);
            }
        }
    }

    /**
     * FR-UI-04 / FR-QST-02 / FR-QST-03: shows the pending question, passes the confirmed answer to
     * the Model, then shows whether it was correct. The Model moves the piece.
     *
     * @param owner window that owns the dialog
     */
    private void askQuestion(Window owner) {
        GameManager.QuestionPrompt question = manager.getQuestionPrompt();
        List<String> answers = manager.getDisplayedAnswers();
        int chosen = QuestionDialog.ask(owner, manager.getQuestionPlayer().getName(),
                question.level(), question.text(), answers);
        GameManager.AnswerResult result = manager.confirmAnswer(chosen);
        boolean correct = result.correct();
        if (!correct) tone = Feedback.PENALTY;
        else if (tone == Feedback.NORMAL) tone = Feedback.SUCCESS;
        QuestionDialog.showResult(owner, correct, answers.get(chosen), result.answer());
    }

    /**
     * Updates the current game screen after a dice roll, move, or capture.
     *
     * @param event the event published by the game manager
     */
    @Override
    public void onGameEvent(GameEvent event) {
        if (game == null || event.game() != game) {
            return;
        }

        if (event.type() == GameEvent.Type.PIECE_CAPTURED) {
            Piece capturedPiece = event.piece();
            Player owner = game.getOwner(capturedPiece);
            int pieceNumber = owner.getPieces().indexOf(capturedPiece) + 1;

            outcome.add(owner.getName() + "'s piece " + pieceNumber
                    + " was captured and returned to the castle.");
            return;
        }

        if (event.type() == GameEvent.Type.DICE_ROLLED
                || (event.type() == GameEvent.Type.PIECE_MOVED && !game.isFinished())) {
            refreshView();
        }
    }

    /** Refreshes the active game and exposes moves only while waiting for a selection. */
    public void refreshView() {
        if (rolling || game == null || manager.getActiveGame() != game) {
            return;
        }
        List<Move> moves = acceptingActions && game.getStatus() == GameStatus.ACTIVE
                && game.getTurnStatus() == TurnStatus.AWAITING_MOVE
                ? manager.getLegalMoves() : List.of();
        if (game.isFinished()) pendingRoller = null;
        view.refresh(game, moves, pendingRoller);

        if (game.isFinished() && !completionNotified) {
            acceptingActions = false;
            completionNotified = true;
            // Integration callback: stop Roni's timer, retain its final value,
            // and navigate to ResultsView. No history saving in Iteration 1.
            onFinished.accept(game);
        }
    }

    /**
     * Forward actual timer updates here; this Controller does not own a timer.
     *
     * @param elapsedTime formatted game clock text
     */
    public void updateElapsedTime(String elapsedTime) {
        if (acceptingActions && game != null && !game.isFinished()) {
            view.updateTimer(Objects.requireNonNull(elapsedTime));
        }
    }

    /**
     * Call only after leave confirmation, or when disposing this game screen.
     * Model abandonment and timer cleanup remain with their respective owners.
     */
    public void deactivate() {
        acceptingActions = false;
        pendingRoller = null;
        view.stopDiceEffects();
        rolling = false;
        manager.removeListener(this);
        view.setOnRoll(() -> { });
        view.setOnNextPlayer(() -> { });
        view.setOnMoveSelected(move -> { });
        view.setOnRules(() -> { });
        view.setOnLeaveGame(() -> { });
    }

    /**
     * Guards against stale screens and out-of-turn input.
     *
     * @param expected required turn phase
     * @return true if the active screen can accept this action
     */
    private boolean canAct(TurnStatus expected) {
        return acceptingActions && !rolling && pendingRoller == null && game != null
                && manager.getActiveGame() == game
                && game.getStatus() == GameStatus.ACTIVE
                && game.getTurnStatus() == expected;
    }

    /**
     * Returns the matching legal move or null if the request is stale.
     *
     * @param requested choice received from the interface
     * @return corresponding current legal move, or null if unavailable
     */
    private Move findCurrentMove(Move requested) {
        if (requested == null) {
            return null;
        }
        return manager.getLegalMoves().stream()
                .filter(move -> move.getPiece() == requested.getPiece()
                        && move.getDestinationIndex() == requested.getDestinationIndex()
                        && move.isCastleExit() == requested.isCastleExit()
                        && move.isPartial() == requested.isPartial())
                .findFirst().orElse(null);
    }

    /** Reports a rejected action and restores the controls for the current state. */
    private void reportActionFailure() {
        // No attempt to repair or invent Model state after a rejected action.
        view.showMessage("The action could not be completed. Please check the current game state.", Feedback.PENALTY);
        refreshView();
    }
}
