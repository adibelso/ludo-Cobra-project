package Controller;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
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
import ModelPackage.Question;
import ModelPackage.SurpriseType;
import ModelPackage.TurnStatus;
import ViewPackage.GameView;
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
        view.setOnMoveSelected(this::selectMove);
        view.setOnRules(onRules);
        view.setOnLeaveGame(onLeaveRequested);
    }

    public GameView getView() {
        return view;
    }

    public Game getGame() {
        return game;
    }

    /**
     * Uses Model validation and board creation. Unsupported difficulties remain
     * unsupported: the caller should present a suitable message before navigation.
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
                refreshView();
                view.showRoll(roll, roller.getName());
                view.showMessage(rollMessage(game, roller, roll));
            });
        } catch (IllegalArgumentException | IllegalStateException exception) {
            rolling = false;
            reportActionFailure();
        }
    }

    /** Describe a roll after the model has resolved any cancellation or automatic turn change. */
    static String rollMessage(Game game, Player roller, DiceRoll roll) {
        if (game.getTurnStatus() == TurnStatus.AWAITING_MOVE) {
            return roller.getName() + " rolled " + roll.getStepsResult() + ". Choose a highlighted piece.";
        }
        // A cancelled six clears the roll even if every opponent skips and the roller plays next.
        if (roll.isSix() && game.getCurrentRoll() == null) {
            return roller.getName() + " rolled a third consecutive normal 6. This roll is cancelled. "
                    + game.getCurrentPlayer().getName() + " plays next.";
        }
        if (roll.isSix()) {
            return roller.getName() + " has no legal move, but the 6 earns another roll.";
        }
        return roller.getName() + " rolled " + roll.getStepsResult() + " and has no legal move. "
                + game.getCurrentPlayer().getName() + " plays next.";
    }

    /** Rechecks the requested move against the active turn before resolving its effects. */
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

            // Executes movement, capture, finishing and turn advancement in Model.
            manager.executeMove(currentMove);

            view.showMessage(diceMoveMessage(player.getName(), pieceNumber, currentMove));
            handleSquareEffects();

            if (game.getFinishingOrder().size() > previousRankCount
                    && player.hasFinished(game.getBoard())) {
                int rank = game.getFinishingOrder().indexOf(player) + 1;
                view.showMessage(player.getName() + " finished in position " + rank + ".");
            }

            if (!game.isFinished()) {
                if (game.getCurrentPlayer() == player) {
                    view.showMessage(player.getName() + " rolls again.");
                } else {
                    view.showMessage(game.getCurrentPlayer().getName() + " plays next.");
                }
            }

            if (game.isFinished()) {
                refreshView();
            }
        } catch (IllegalArgumentException | IllegalStateException exception) {
            reportActionFailure();
        } finally {
            handlingAction = false;
        }
    }

    /** Use the original dice path even if a subsequent square effect has already moved the piece. */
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
            manager.pollNotices().forEach(view::showMessage);
            if (game.isFinished() || game.getTurnStatus() != TurnStatus.AWAITING_ANSWER) {
                return;
            }
            askQuestion(owner);
        }
    }

    /** Present queued effects, including any triggered by choosing a setback target. */
    private void showPendingSurprises(Window owner) {
        SurpriseType surprise;
        while ((surprise = manager.pollSurprise()) != null) {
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
     */
    private void askQuestion(Window owner) {
        Question question = manager.getPendingQuestion();
        List<String> answers = manager.getDisplayedAnswers();
        int chosen = QuestionDialog.ask(owner, manager.getQuestionPlayer().getName(),
                question.getLevel(), question.getText(), answers);
        boolean correct = manager.answerQuestion(chosen);
        QuestionDialog.showResult(owner, correct, answers.get(chosen), question.getCorrectAnswer());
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

            view.showMessage(owner.getName() + "'s piece " + pieceNumber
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
        view.refresh(game, moves);

        if (game.isFinished() && !completionNotified) {
            acceptingActions = false;
            completionNotified = true;
            // Integration callback: stop Roni's timer, retain its final value,
            // and navigate to ResultsView. No history saving in Iteration 1.
            onFinished.accept(game);
        }
    }

    /** Forward actual timer updates here; this Controller does not own a timer. */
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
        view.stopDiceEffects();
        rolling = false;
        manager.removeListener(this);
        view.setOnRoll(() -> { });
        view.setOnMoveSelected(move -> { });
        view.setOnRules(() -> { });
        view.setOnLeaveGame(() -> { });
    }

    private boolean canAct(TurnStatus expected) {
        return acceptingActions && !rolling && game != null
                && manager.getActiveGame() == game
                && game.getStatus() == GameStatus.ACTIVE
                && game.getTurnStatus() == expected;
    }

    /** Returns the matching legal move or null if the request is stale. */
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

    private Map<Piece, Integer> snapshotPositions() {
        Map<Piece, Integer> positions = new IdentityHashMap<>();
        for (Player player : game.getPlayers()) {
            for (Piece piece : player.getPieces()) {
                positions.put(piece, piece.getPathIndex());
            }
        }
        return positions;
    }

    /** Compares previous positions with the current board to report captured pieces. */
    private void describeCaptures(Map<Piece, Integer> previousPositions) {
        for (Player player : game.getPlayers()) {
            for (int index = 0; index < player.getPieces().size(); index++) {
                Piece piece = player.getPieces().get(index);
                Integer previous = previousPositions.get(piece);
                if (previous != null && previous != Piece.CASTLE_INDEX && piece.isInCastle()) {
                    view.showMessage(player.getName() + "'s piece " + (index + 1)
                            + " was captured and returned to the castle.");
                }
            }
        }
    }

    private void reportActionFailure() {
        // No attempt to repair or invent Model state after a rejected action.
        view.showMessage("The action could not be completed. Please check the current game state.");
        refreshView();
    }
}
