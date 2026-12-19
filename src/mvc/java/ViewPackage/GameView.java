package ViewPackage;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

import ModelPackage.Board;
import ModelPackage.DiceRoll;
import ModelPackage.Game;
import ModelPackage.Difficulty;
import ModelPackage.DifficultyConfig;
import ModelPackage.GameStatus;
import ModelPackage.HomeSquare;
import ModelPackage.Move;
import ModelPackage.Player;
import ModelPackage.PlayerColor;
import ModelPackage.Square;
import ModelPackage.StartSquare;
import ModelPackage.TurnStatus;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;

/**
 * Iteration 1 game screen. The controller supplies game state and legal moves.
 * All dice, turn and movement decisions remain in the existing Model.
 * Timer updates and confirmed navigation are supplied by their owners.
 */
public final class GameView {
    private final BorderPane root = new BorderPane();
    private final BorderPane body = new BorderPane();
    private final BoardView boardView = new BoardView();
    private final Label difficulty = Ui.label("Easy", "eyebrow");
    private final Label timer = Ui.label("00:00", "body");
    private final Label currentPlayer = Ui.label("", "turn-name");
    private final Label playerColor = new Label();
    private final Label badge = new Label();
    private final Label prompt = Ui.label("Tap the dice to roll", "turn-instruction");
    /** Visual priority of the single current gameplay outcome. */
    public enum Feedback { NORMAL, WARNING, SUCCESS, PENALTY }

    private final Label formula = Ui.label("", "movement-formula");
    private final Label movementHint = Ui.label("", "movement-hint");
    private final VBox rollSummary = new VBox(6, formula, movementHint);
    private final Label feedback = Ui.label("", "game-feedback");
    private final Button nextPlayer = new Button("Next Player");
    private final GridPane moveButtons = new GridPane();
    private final VBox playerRows = new VBox(6);
    private final BoardLegend legend = new BoardLegend();
    private final VBox sidePanel = new VBox(12);
    private final ScrollPane sideScroll;
    private static final PseudoClass ROLLING = PseudoClass.getPseudoClass("rolling");
    private final DiceSound diceSound;
    private final ToggleButton soundToggle = new ToggleButton();
    private final DiceButton rollButton = new DiceButton();
    private final HBox toolbar = new HBox(10);
    private final Label diceHeading = Ui.label("DICE", "eyebrow");
    private final Label diceHint =
            Ui.label("A 6 earns another roll. The third consecutive normal 6 is cancelled.", "muted");
    private final HBox diceRow = new HBox(12);
    private final VBox turnCard = new VBox(6);
    private final VBox diceCard = new VBox(12);
    private final HBox gameInfo = new HBox(12);
    private final HBox narrowControls = new HBox(12);
    private final VBox movesCard;
    private final VBox playersCard;
    private Runnable onRoll = () -> { };
    private Runnable onRules = () -> { };
    private Runnable onLeave = () -> { };
    private Consumer<Move> onMoveSelected = move -> { };
    private final Button rulesButton = Ui.button("Rules", "secondary", () -> onRules.run());
    private final Button leaveButton = Ui.button("Back to Menu", "secondary", () -> onLeave.run());
    private Boolean narrowLayout;
    private Boolean compactLayout;
    private Game lastGame;

    private static final double COMPACT_HEIGHT = 1040;

    /** Creates a standalone game with sound enabled. */
    public GameView() {
        this(new SimpleBooleanProperty(true));
    }

    /**
     * Builds the game screen with the current application's sound preference.
     *
     * @param soundEnabled shared preference for dice audio
     */
    public GameView(BooleanProperty soundEnabled) {
        this(soundEnabled, null);
    }

    /**
     * Reuse the output prepared while the players were choosing their settings.
     * @param soundEnabled shared sound preference
     * @param setup source of the prepared output, or null for standalone views
     */
    public GameView(BooleanProperty soundEnabled, GameSetupView setup) {
        diceSound = setup == null ? new DiceSound() : setup.takeSound();
        root.setPadding(new Insets(0, 16, 16, 16));
        root.setMinSize(0, 0);

        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.getStyleClass().add("game-header");
        Label cobra = Ui.label("COBRA", "brand");
        Label ludo = Ui.label("Ludo", "brand");
        ludo.getStyleClass().add("game-title");
        // Keep the source pixels available for HiDPI output.
        ImageView mascot = Ui.logo("/images/cobra-mark.png", 44);
        mascot.setSmooth(true);
        HBox brand = new HBox(5, mascot, cobra, ludo);
        HBox.setMargin(mascot, new Insets(0, 4, 0, 0));
        brand.setAlignment(Pos.CENTER_LEFT);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        rulesButton.getStyleClass().add("game-rules");
        toolbar.getChildren().addAll(brand, spacer, rulesButton, leaveButton);
        BorderPane.setMargin(toolbar, new Insets(0, 0, 6, 0));
        timer.setAccessibleText("Elapsed game time");
        root.setTop(toolbar);

        rollButton.setOnAction(event -> onRoll.run());
        narrowControls.getStyleClass().add("narrow-controls");
        narrowControls.setFillHeight(false);
        diceCard.getStyleClass().add("dice-card");
        diceCard.setMaxHeight(Region.USE_PREF_SIZE);
        diceRow.setAlignment(Pos.CENTER);
        HBox.setHgrow(rollSummary, Priority.ALWAYS);
        rollSummary.setMinWidth(0);
        rollButton.setMinWidth(Region.USE_PREF_SIZE);
        nextPlayer.getStyleClass().add("primary");
        nextPlayer.setMaxWidth(Double.MAX_VALUE);
        nextPlayer.setVisible(false);
        nextPlayer.managedProperty().bind(nextPlayer.visibleProperty());
        diceRow.getChildren().add(rollButton);
        diceCard.getChildren().addAll(diceHeading, diceRow, diceHint);

        configureSound(soundEnabled);
        gameInfo.getChildren().addAll(difficulty, timer, soundToggle);
        gameInfo.getStyleClass().add("game-info");
        HBox.setHgrow(difficulty, Priority.ALWAYS);
        timer.getStyleClass().add("game-clock");
        badge.getStyleClass().add("turn-badge");
        playerColor.getStyleClass().add("turn-color");
        playerColor.setMinWidth(Region.USE_PREF_SIZE);
        HBox identity = new HBox(6, currentPlayer, playerColor);
        identity.setAlignment(Pos.BASELINE_LEFT);
        // JavaFX 17 has no CSS letter spacing. Keep the spoken title unspaced.
        Label heading = Ui.label(String.join("\u200A", "CURRENT TURN".split("")), "turn-heading");
        heading.setAccessibleText("Current turn");
        VBox details = new VBox(5, heading, identity);
        HBox.setHgrow(details, Priority.ALWAYS);
        HBox header = new HBox(12, badge, details);
        header.setAlignment(Pos.CENTER_LEFT);
        turnCard.getStyleClass().add("turn-card");
        turnCard.getChildren().addAll(header, prompt);
        moveButtons.setPadding(new Insets(0, 3, 0, 3));
        moveButtons.setHgap(10);
        moveButtons.setVgap(10);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(50);
            moveButtons.getColumnConstraints().add(column);
        }
        moveButtons.managedProperty().bind(moveButtons.visibleProperty());
        Label movesHeading = Ui.label("AVAILABLE MOVES", "eyebrow");
        movesHeading.visibleProperty().bind(moveButtons.visibleProperty());
        movesHeading.managedProperty().bind(movesHeading.visibleProperty());
        movesCard = new VBox(8, movesHeading, moveButtons, nextPlayer);
        playersCard = new VBox(8, Ui.label("PLAYERS", "eyebrow"), playerRows);
        movesCard.managedProperty().bind(movesCard.visibleProperty());
        sideScroll = Ui.scroll(sidePanel);
        sideScroll.setMinWidth(0);
        sideScroll.setPadding(Insets.EMPTY);
        HBox.setHgrow(turnCard, Priority.ALWAYS);
        HBox.setHgrow(diceCard, Priority.ALWAYS);
        sidePanel.getChildren().addAll(gameInfo, movesCard, feedback, playersCard, legend);
        legend.expandedProperty().addListener((obs, old, expanded) -> {
            // Wait for the new content height before scrolling to the expanded entries.
            Platform.runLater(() -> {
                if (legend.isExpanded() != expanded) return;
                root.layout();
                sideScroll.setVvalue(expanded ? sideScroll.getVmax() : sideScroll.getVmin());
            });
        });
        sidePanel.setMinHeight(Region.USE_PREF_SIZE);

        body.setCenter(boardView);
        body.setMinSize(0, 0);
        root.setCenter(body);

        boardView.setOnMoveSelected(move -> onMoveSelected.accept(move));
        root.widthProperty().addListener((observable, oldWidth, width) ->
                arrangePanels(width.doubleValue() < 960));
        root.heightProperty().addListener((observable, oldHeight, height) ->
                applyDensity(height.doubleValue() > 0 && height.doubleValue() < COMPACT_HEIGHT));
        arrangePanels(false);
        applyDensity(false);
    }

    /**
     * Keep the speaker icon, accessible name and session preference in sync.
     *
     * @param enabled whether dice sound should play
     */
    private void configureSound(BooleanProperty enabled) {
        SVGPath icon = new SVGPath();
        String speaker = "M1 7 H5 L10 3 V17 L5 13 H1 Z ";
        String waves = "M13 7 Q16 10 13 13 M16 4 Q22 10 16 16";
        String muted = "M13 7 L19 13 M19 7 L13 13";
        icon.contentProperty().bind(Bindings.when(soundToggle.selectedProperty())
                .then(speaker + waves).otherwise(speaker + muted));
        soundToggle.setGraphic(icon);
        soundToggle.getStyleClass().add("dice-sound");
        soundToggle.selectedProperty().bindBidirectional(enabled);
        Tooltip tooltip = new Tooltip();
        tooltip.textProperty().bind(Bindings.when(soundToggle.selectedProperty())
                .then("Dice sound on").otherwise("Dice sound off"));
        soundToggle.setTooltip(tooltip);
        soundToggle.accessibleTextProperty().bind(tooltip.textProperty());
        soundToggle.setOnAction(event -> {
            if (!soundToggle.isSelected()) diceSound.stop();
        });
        // Standalone game views may not have passed through setup.
        root.sceneProperty().addListener((obs, previous, scene) -> {
            if (scene != null) diceSound.prepare();
        });
    }

    /** {@return root node of this screen} */
    public Parent getRoot() { return root; }

    /**
     * Only a deliberate activation can acknowledge a turn with no available move.
     *
     * @param handler action to invoke from the corresponding control
     */
    public void setOnNextPlayer(Runnable handler) {
        nextPlayer.setOnAction(event -> handler.run());
    }

    /**
     * Registers the action invoked when the dice are pressed.
     *
     * @param handler action to invoke from the corresponding control
     */
    public void setOnRoll(Runnable handler) {
        onRoll = Objects.requireNonNull(handler);
    }

    /**
     * Registers the action for opening the rules.
     *
     * @param handler action to invoke from the corresponding control
     */
    public void setOnRules(Runnable handler) {
        onRules = Objects.requireNonNull(handler);
    }

    /**
     * Registers the action that requests confirmation before leaving.
     *
     * @param handler action to invoke from the corresponding control
     */
    public void setOnLeaveGame(Runnable handler) {
        onLeave = Objects.requireNonNull(handler);
    }

    /**
     * Registers the action for a legal piece choice.
     *
     * @param handler action to invoke from the corresponding control
     */
    public void setOnMoveSelected(Consumer<Move> handler) {
        onMoveSelected = Objects.requireNonNull(handler);
    }

    /**
     * Updates the board and turn controls from the game and its currently legal moves.
     *
     * @param game game whose current state is being processed
     * @param legalMoves choices available for this roll
     */
    public void refresh(Game game, List<Move> legalMoves) {
        refresh(game, legalMoves, null);
    }

    /**
     * Show the previous roller during a handoff while identifying the model's active player.
     *
     * @param game game whose current state is being processed
     * @param legalMoves choices available for this roll
     * @param pendingRoller last roller awaiting acknowledgement, or null during normal play
     */
    public void refresh(Game game, List<Move> legalMoves, Player pendingRoller) {
        Objects.requireNonNull(game);
        Objects.requireNonNull(legalMoves);
        boolean initial = lastGame != game;
        lastGame = game;
        if (initial) {
            clearRoll();
            legend.showBoard(game);
        }
        boolean pending = pendingRoller != null;
        if (pending != nextPlayer.isVisible()) sideScroll.setVvalue(0);
        nextPlayer.setVisible(pending);
        nextPlayer.setDisable(!pending);
        positionMoveControls();
        boolean active = game.getStatus() == GameStatus.ACTIVE;
        boolean choosingMove = !pending && active && game.getTurnStatus() == TurnStatus.AWAITING_MOVE;
        // Moves from an earlier roll must never remain selectable.
        List<Move> displayedMoves = choosingMove ? List.copyOf(legalMoves) : List.of();
        boardView.render(game, displayedMoves);
        difficulty.setText(title(game.getDifficulty().name()));
        Player player = pending ? pendingRoller : game.getCurrentPlayer();
        currentPlayer.setText(player.getName());
        String color = player.getColor().name();
        badge.setText(color.substring(0, 1));
        playerColor.setText("(" + title(color) + ")");
        turnCard.setStyle("-turn-accent: " + BoardView.hex(player.getColor()) + ";");
        rollButton.prepare(game, !pending && active && game.getTurnStatus() == TurnStatus.AWAITING_ROLL);
        prompt.setText(pending ? "No move possible. Press Next Player"
                : game.isFinished() ? "Game finished" : switch (game.getTurnStatus()) {
            case AWAITING_ROLL -> "Tap the dice to roll";
            case AWAITING_MOVE -> displayedMoves.isEmpty() ? "No legal move" : "Choose a highlighted piece";
            case AWAITING_ANSWER -> "Answer the question";
            case AWAITING_TARGET -> "Choose an opponent";
            case RESOLVING -> "Resolving the current move";
        });
        refreshMoves(game, displayedMoves);
        refreshPlayers(game);
    }

    /**
     * Keep the last board state visible while the dice move, without exposing new moves.
     *
     * @param reveal callback that displays the real roll when animation ends
     */
    public void animateRoll(Runnable reveal) {
        sideScroll.setVvalue(sideScroll.getVmin());
        prompt.setText("Rolling...");
        // Reserve the space for the result without showing stale values or instructions.
        feedback.setVisible(false);
        rollSummary.setVisible(false);
        diceCard.pseudoClassStateChanged(ROLLING, true);
        if (soundToggle.isSelected()) diceSound.play();
        rollButton.animateRoll(() -> {
            diceSound.stop();
            diceCard.pseudoClassStateChanged(ROLLING, false);
            feedback.setVisible(true);
            rollSummary.setVisible(true);
            reveal.run();
        });
    }

    /** Discard pending presentation callbacks when the game screen closes. */
    public void stopDiceEffects() {
        diceSound.close();
        rollButton.stopEffects();
        diceCard.pseudoClassStateChanged(ROLLING, false);
    }

    /**
     * Disables the roll button while the last dice result is being displayed
     * before the next turn.
     */
    public void disableRollButton() {
        rollButton.setDisable(true);
    }

    /**
     * Mirrors the target dialog selection while the model waits for the same setback.
     *
     * @param choosingPiece whether the opponent has been chosen
     */
    public void showTargetStep(boolean choosingPiece) {
        prompt.setText(choosingPiece ? "Choose a piece" : "Choose an opponent");
    }

    /** Reset the formula and faces together when a new player accepts the controls. */
    public void clearRoll() {
        rollButton.clearResult();
        formula.setText(lastGame.getDifficulty() == Difficulty.EASY ? "Move = S" : "M = S × (N − 1)");
        movementHint.setText("Roll to see this turn’s movement.");
    }

    /**
     * Display the actual roll and model result without recalculating movement in the view.
     *
     * @param roll dice results for this action
     * @param playerName display name of the player who rolled
     */
    public void showRoll(DiceRoll roll, String playerName) {
        int steps = roll.getStepsResult();
        Integer special = roll.getSpecialResult();
        int movement = roll.getMovementValue();
        rollButton.showResult(lastGame, roll);
        String explanation = "Leaving the castle needs a 6.";
        if (special == null) {
            formula.setText("Move = S = " + movement);
        } else {
            formula.setText("M = S × (N − 1)\n= " + steps + " × (" + special + " − 1) = " + movement);
            explanation = "Shared routes move M. Home lane moves S = " + steps + ". " + explanation;
        }
        movementHint.setText(playerName + " rolled. " + explanation);
        rollButton.setAccessibleText("Roll the dice. " + playerName + " rolled " + steps
                + (special == null ? "" : ", special die " + special) + ", movement " + movement);
    }

    /**
     * Called by the timer integration; this screen does not start a timer.
     *
     * @param elapsedTime formatted game clock text
     */
    public void updateTimer(String elapsedTime) {
        timer.setText(Objects.requireNonNull(elapsedTime));
    }

    /**
     * Displays contextual feedback for the current action.
     *
     * @param message feedback for the current turn
     */
    public void showMessage(String message) {
        showMessage(message, Feedback.NORMAL);
    }

    /**
     * Replace the previous action with a single, wrapping outcome card.
     *
     * @param message feedback for the current turn
     * @param tone feedback style for the message
     */
    public void showMessage(String message, Feedback tone) {
        feedback.setText(message);
        feedback.getStyleClass().setAll("label", "game-feedback", tone.name().toLowerCase(Locale.ROOT));
    }

    /**
     * Present only the controller's choices. Even a sole move waits for an explicit action.
     *
     * @param game game whose current state is being processed
     * @param legalMoves choices available for this roll
     */
    private void refreshMoves(Game game, List<Move> legalMoves) {
        moveButtons.getChildren().clear();
        moveButtons.setVisible(!legalMoves.isEmpty());
        movesCard.setVisible(nextPlayer.isVisible() || !legalMoves.isEmpty());
        Player player = game.getCurrentPlayer();
        for (int index = 0; index < legalMoves.size(); index++) {
            Move move = legalMoves.get(index);
            int number = player.getPieces().indexOf(move.getPiece()) + 1;
            String id = player.getColor().name().substring(0, 1) + number;
            String origin = move.isCastleExit() ? "Castle"
                    : location(game, move.getPiece().getPathIndex());
            String target = location(game, move.getDestinationIndex());
            Button card = Ui.button(origin + " → " + target, "move-button", () -> onMoveSelected.accept(move));
            Label pieceBadge = colorBadge(player, id);
            if (player.getColor() == PlayerColor.YELLOW) pieceBadge.getStyleClass().add("yellow");
            card.setGraphic(pieceBadge);
            card.setMaxHeight(Double.MAX_VALUE);
            card.setAccessibleText(id + " from " + origin + " to " + target);
            card.setAlignment(Pos.CENTER_LEFT);
            card.setWrapText(true);
            card.setMaxWidth(Double.MAX_VALUE);
            card.setOnMouseEntered(event -> boardView.preview(move));
            card.setOnMouseExited(event -> boardView.clearPreview(move));
            moveButtons.add(card, index % 2, index / 2);
        }
    }

    /**
     * Distinguish each endpoint, including individual home lane squares.
     *
     * @param game game whose current state is being processed
     * @param index position on the piece route
     * @return name of the origin or destination shown on a move card
     */
    private static String location(Game game, int index) {
        Board board = game.getBoard();
        var color = game.getCurrentPlayer().getColor();
        Square square = board.getSquareAt(color, index);
        if (square instanceof HomeSquare home) {
            if (home.isFinalSquare()) return "Finish";
            int length = DifficultyConfig.forDifficulty(game.getDifficulty()).getHomePathLength();
            int first = board.getRoute(color).size() - length;
            return "Home " + (index - first + 1);
        }
        if (index == 0) return "Start";
        return (square instanceof StartSquare ? "Start #" : "#") + (square.getId() + 1);
    }

    /**
     * Adds a player colour marker to the sidebar.
     *
     * @param player player involved in this action
     * @param text identifier displayed on the badge
     * @return player-coloured marker containing the supplied text
     */
    private static Label colorBadge(Player player, String text) {
        Label badge = new Label(text);
        badge.getStyleClass().add("player-badge");
        badge.setStyle("-fx-background-color: " + BoardView.hex(player.getColor()) + ";");
        return badge;
    }

    /**
     * Keep every player's progress visible alongside rank or a pending skipped turn.
     *
     * @param game game whose current state is being processed
     */
    private void refreshPlayers(Game game) {
        playerRows.getChildren().clear();
        for (Player player : game.getPlayers()) {
            String color = title(player.getColor().name());
            Label name = Ui.label(player.getName(), "player-name");
            name.setMinWidth(0);
            long finished = player.getPieces().stream()
                    .filter(piece -> piece.isFinished(game.getBoard(), player.getColor())).count();
            Label progress = new Label("Home " + finished + "/" + player.getPieces().size());
            progress.getStyleClass().add("home-chip");
            progress.setMinWidth(Region.USE_PREF_SIZE);
            Label colorText = new Label(color);
            colorText.getStyleClass().add("muted");
            colorText.setMinWidth(Region.USE_PREF_SIZE);
            HBox row = new HBox(8, colorBadge(player, color.substring(0, 1)), name, colorText);
            row.getStyleClass().add("player-row");
            row.setAlignment(Pos.CENTER_LEFT);
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            row.getChildren().add(spacer);
            int rank = game.getFinishingOrder().indexOf(player);
            if (rank >= 0 || player.isSkippingNextTurn()) {
                Label status = new Label(rank >= 0 ? "Rank " + (rank + 1) : "Skip next");
                status.setMinWidth(Region.USE_PREF_SIZE);
                row.getChildren().add(status);
            }
            row.getChildren().add(progress);
            if (!game.isFinished() && player == game.getCurrentPlayer()) {
                row.getStyleClass().add("active-player");
            }
            playerRows.getChildren().add(row);
        }
    }

    /** Keep the same handoff action beside the dice on short windows. */
    private void positionMoveControls() {
        VBox container = Boolean.TRUE.equals(narrowLayout) && nextPlayer.isVisible() ? turnCard : sidePanel;
        if (movesCard.getParent() == container) return;
        if (container == turnCard) {
            sidePanel.getChildren().remove(movesCard);
            turnCard.getChildren().add(movesCard);
        } else {
            turnCard.getChildren().remove(movesCard);
            sidePanel.getChildren().add(sidePanel.getChildren().indexOf(feedback), movesCard);
        }
    }

    /**
     * Keep separate turn and dice cards at both densities.
     *
     * @param compact whether to use tighter vertical spacing
     */
    private void applyDensity(boolean compact) {
        if (compactLayout != null && compactLayout == compact) return;
        compactLayout = compact;
        for (Label label : List.of(diceHeading, diceHint)) {
            label.setManaged(!compact);
            label.setVisible(!compact);
        }
        if (compact) {
            root.getStyleClass().add("game-compact");
            root.setPadding(new Insets(0, 12, 10, 12));
        } else {
            root.getStyleClass().remove("game-compact");
            root.setPadding(new Insets(0, 16, 16, 16));
        }
    }

    /**
     * Places the controls below the board in narrow windows and beside it otherwise.
     *
     * @param narrow whether to place controls below the board
     */
    private void arrangePanels(boolean narrow) {
        if (narrowLayout != null && narrowLayout == narrow) return;
        narrowLayout = narrow;
        legend.pseudoClassStateChanged(PseudoClass.getPseudoClass("narrow"), narrow);
        positionMoveControls();
        body.setRight(null);
        body.setBottom(null);
        if (narrow) {
            // Keep the handoff within reach without scrolling past the dice on short screens.
            sidePanel.getChildren().remove(gameInfo);
            toolbar.getChildren().add(toolbar.getChildren().indexOf(rulesButton), gameInfo);
            diceRow.getChildren().remove(rollSummary);
            diceCard.getChildren().add(2, rollSummary);
            // Keep Roll visible beside the turn card even at the minimum window height.
            sidePanel.getChildren().removeAll(turnCard, diceCard);
            turnCard.setPrefWidth(320);
            diceCard.setPrefWidth(250);
            narrowControls.getChildren().setAll(turnCard, diceCard);
            sidePanel.getChildren().add(0, narrowControls);
            sideScroll.setPrefWidth(-1);
            // Keep the toolbar and minimum board height visible on short windows.
            sideScroll.prefHeightProperty().bind(Bindings.min(240, root.heightProperty().subtract(270)));
            sideScroll.setMinHeight(120);
            sideScroll.setMaxWidth(Double.MAX_VALUE);
            BorderPane.setMargin(sideScroll, new Insets(8, 0, 0, 0));
            body.setBottom(sideScroll);
        } else {
            if (toolbar.getChildren().remove(gameInfo)) {
                sidePanel.getChildren().add(0, gameInfo);
            }
            diceCard.getChildren().remove(rollSummary);
            diceRow.getChildren().add(rollSummary);
            sidePanel.getChildren().remove(narrowControls);
            narrowControls.getChildren().clear();
            turnCard.setPrefWidth(Region.USE_COMPUTED_SIZE);
            diceCard.setPrefWidth(Region.USE_COMPUTED_SIZE);
            sidePanel.getChildren().addAll(1, List.of(turnCard, diceCard));
            sideScroll.setMinHeight(0);
            sideScroll.prefHeightProperty().unbind();
            sideScroll.setPrefHeight(-1);
            sideScroll.setPrefWidth(430);
            sideScroll.setMaxWidth(430);
            BorderPane.setMargin(sideScroll, new Insets(0, 0, 0, 16));
            body.setRight(sideScroll);
        }
    }

    /**
     * Converts an internal name to a readable caption.
     *
     * @param text name to capitalise
     * @return display label with initial capital
     */
    private static String title(String text) {
        return text.substring(0, 1) + text.substring(1).toLowerCase(Locale.ROOT);
    }
}
