package ViewPackage;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

import ModelPackage.Board;
import ModelPackage.DiceRoll;
import ModelPackage.Game;
import ModelPackage.GameStatus;
import ModelPackage.HomeSquare;
import ModelPackage.Move;
import ModelPackage.Player;
import ModelPackage.Square;
import ModelPackage.TurnStatus;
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
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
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
    private final Label rollSummary = Ui.label("No roll yet", "muted");
    private final VBox moveButtons = new VBox(8);
    private final VBox playerRows = new VBox(8);
    private final VBox messages = new VBox(8);
    private final VBox sidePanel = new VBox(12);
    private final ScrollPane sideScroll;
    private static final PseudoClass ROLLING = PseudoClass.getPseudoClass("rolling");
    private final DiceSound diceSound = new DiceSound();
    private final ToggleButton soundToggle = new ToggleButton();
    private final DiceButton rollButton = new DiceButton();
    private final FlowPane toolbar = new FlowPane(12, 8);
    private final Label turnHeading = Ui.label("CURRENT TURN", "eyebrow");
    private final Label diceHeading = Ui.label("DICE", "eyebrow");
    private final Label diceHint =
            Ui.label("A 6 earns another roll. The third consecutive normal 6 is cancelled.", "muted");
    private final HBox diceRow = new HBox(12);
    private final VBox turnCard = new VBox(6);
    private final VBox diceCard = new VBox(12);
    private final HBox narrowControls = new HBox(12);
    private final VBox movesCard;
    private final VBox playersCard;
    private final VBox messagesCard;
    private Runnable onRoll = () -> { };
    private Runnable onRules = () -> { };
    private Runnable onLeave = () -> { };
    private Consumer<Move> onMoveSelected = move -> { };
    private final Button rulesButton = Ui.button("Rules", "secondary", () -> onRules.run());
    private final Button leaveButton = Ui.button("Back to Menu", "secondary", () -> onLeave.run());
    private Boolean narrowLayout;
    private Boolean compactLayout;
    private int messageLimit = 4;
    private Game lastGame;

    private static final double COMPACT_HEIGHT = 1040;

    /** Creates a standalone game with sound enabled. */
    public GameView() {
        this(new SimpleBooleanProperty(true));
    }

    /** Builds the game screen with the current application's sound preference. */
    public GameView(BooleanProperty soundEnabled) {
        root.setPadding(new Insets(12, 16, 16, 16));
        root.setMinSize(0, 0);

        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(0, 0, 12, 0));
        toolbar.getChildren().addAll(rulesButton, leaveButton);
        timer.setAccessibleText("Elapsed game time");
        root.setTop(toolbar);

        rollButton.setOnAction(event -> onRoll.run());
        narrowControls.getStyleClass().add("narrow-controls");
        narrowControls.setFillHeight(false);
        diceCard.getStyleClass().add("dice-card");
        diceCard.setMaxHeight(Region.USE_PREF_SIZE);
        diceRow.setAlignment(Pos.CENTER);
        HBox.setHgrow(rollSummary, Priority.ALWAYS);
        diceRow.getChildren().add(rollButton);
        diceCard.getChildren().addAll(diceHeading, diceRow, diceHint);

        configureSound(soundEnabled);
        HBox gameInfo = new HBox(12, difficulty, timer, soundToggle);
        gameInfo.getStyleClass().add("game-info");
        HBox.setHgrow(difficulty, Priority.ALWAYS);
        timer.getStyleClass().add("game-clock");
        badge.getStyleClass().add("turn-badge");
        playerColor.getStyleClass().add("turn-color");
        playerColor.setMinWidth(Region.USE_PREF_SIZE);
        HBox identity = new HBox(6, currentPlayer, playerColor);
        identity.setAlignment(Pos.BASELINE_LEFT);
        VBox details = new VBox(1, turnHeading, identity);
        HBox.setHgrow(details, Priority.ALWAYS);
        HBox header = new HBox(12, badge, details);
        header.setAlignment(Pos.CENTER_LEFT);
        turnCard.getStyleClass().add("turn-card");
        turnCard.getChildren().addAll(header, prompt);
        for (VBox list : List.of(moveButtons, playerRows, messages)) {
            list.getStyleClass().add("card-list");
        }
        movesCard = Ui.card(Ui.label("AVAILABLE MOVES", "eyebrow"), moveButtons);
        playersCard = Ui.card(Ui.label("PLAYERS", "eyebrow"), playerRows);
        messagesCard = Ui.card(Ui.label("GAME UPDATES", "eyebrow"), messages);
        sideScroll = Ui.scroll(sidePanel);
        sideScroll.setMinWidth(0);
        sideScroll.setPadding(Insets.EMPTY);
        HBox.setHgrow(turnCard, Priority.ALWAYS);
        HBox.setHgrow(diceCard, Priority.ALWAYS);
        sidePanel.getChildren().addAll(gameInfo, movesCard, messagesCard, playersCard);
        sidePanel.setMinHeight(Region.USE_PREF_SIZE);

        VBox legend = new VBox(5,
                Ui.label("# Start    ★ Safe    → Arrow    ◆ Finish", "muted"),
                Ui.label("Highlighted pieces can move. A colored border marks a double block.", "muted"));
        legend.setPadding(new Insets(10, 0, 0, 0));
        BorderPane boardArea = new BorderPane(boardView);
        boardArea.setMinSize(0, 0);
        boardArea.setBottom(legend);
        body.setCenter(boardArea);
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

    /** Keep the speaker icon, accessible name and session preference in sync. */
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
        // Only acquire a mixer for a game that actually reaches the screen.
        root.sceneProperty().addListener((obs, previous, scene) -> {
            if (scene != null) diceSound.prepare();
        });
    }

    public Parent getRoot() { return root; }

    public void setOnRoll(Runnable handler) {
        onRoll = Objects.requireNonNull(handler);
    }

    public void setOnRules(Runnable handler) {
        onRules = Objects.requireNonNull(handler);
    }

    public void setOnLeaveGame(Runnable handler) {
        onLeave = Objects.requireNonNull(handler);
    }

    public void setOnMoveSelected(Consumer<Move> handler) {
        onMoveSelected = Objects.requireNonNull(handler);
    }

    /** Updates the board and turn controls from the game and its currently legal moves. */
    public void refresh(Game game, List<Move> legalMoves) {
        Objects.requireNonNull(game);
        Objects.requireNonNull(legalMoves);
        lastGame = game;
        boolean active = game.getStatus() == GameStatus.ACTIVE;
        boolean choosingMove = active && game.getTurnStatus() == TurnStatus.AWAITING_MOVE;
        // Moves from an earlier roll must never remain selectable.
        List<Move> displayedMoves = choosingMove ? List.copyOf(legalMoves) : List.of();
        boardView.render(game, displayedMoves);
        difficulty.setText(title(game.getDifficulty().name()));
        Player player = game.getCurrentPlayer();
        currentPlayer.setText(player.getName());
        String color = player.getColor().name();
        badge.setText(color.substring(0, 1));
        playerColor.setText("(" + title(color) + ")");
        turnCard.setStyle("-turn-accent: " + BoardView.hex(player.getColor()) + ";");
        rollButton.prepare(game, active && game.getTurnStatus() == TurnStatus.AWAITING_ROLL);
        prompt.setText(game.isFinished() ? "Game finished" : switch (game.getTurnStatus()) {
            case AWAITING_ROLL -> game.isSurpriseRollDue()
                    ? "Bonus roll: tap the dice (UltraBoost)" : "Tap the dice to roll";
            case AWAITING_MOVE -> displayedMoves.isEmpty() ? "No legal move" : "Choose a highlighted piece";
            case AWAITING_ANSWER -> "Answer the question";
            case AWAITING_TARGET -> "Choose an opponent";
            case RESOLVING -> "Resolving the current move";
        });
        refreshMoves(game, displayedMoves);
        refreshPlayers(game);
    }

    /** Keep the last board state visible while the dice move, without exposing new moves. */
    public void animateRoll(Runnable reveal) {
        prompt.setText("Rolling...");
        // Reserve the space for the result without showing stale values or instructions.
        rollSummary.setVisible(false);
        moveButtons.setVisible(false);
        diceCard.pseudoClassStateChanged(ROLLING, true);
        if (soundToggle.isSelected()) diceSound.play();
        rollButton.animateRoll(() -> {
            diceCard.pseudoClassStateChanged(ROLLING, false);
            rollSummary.setVisible(true);
            moveButtons.setVisible(true);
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

    /** Mirrors the target dialog selection while the model waits for the same setback. */
    public void showTargetStep(boolean choosingPiece) {
        prompt.setText(choosingPiece ? "Choose a piece" : "Choose an opponent");
    }

    /** Uses the roll returned by rollDice(), even if the Model already passed the turn. */
    public void showRoll(DiceRoll roll, String playerName) {
        Objects.requireNonNull(roll);
        int steps = roll.getStepsResult();
        Integer special = roll.getSpecialResult();
        int movement = roll.getMovementValue();

        rollButton.showResult(lastGame, roll);

        if (special == null) {
            rollSummary.setText(playerName + " rolled " + steps + "\nMovement: " + movement);
            rollButton.setAccessibleText("Roll the steps die. Last result: " + steps);
        } else {
            rollSummary.setText(playerName + " rolled\nSteps (S): " + steps
                    + " · Special die (N): " + special + "\nMovement (M): " + movement);
            rollButton.setAccessibleText("Roll the dice. Last results: steps " + steps
                    + ", special die " + special + ", movement " + movement);
        }
    }
    
    /** Called by the timer integration; this screen does not start a timer. */
    public void updateTimer(String elapsedTime) {
        timer.setText(Objects.requireNonNull(elapsedTime));
    }

    public void showMessage(String message) {
        Label label = Ui.label(Objects.requireNonNull(message), "body");
        messages.getChildren().add(0, label);
        trimMessages();
    }

    private void trimMessages() {
        while (messages.getChildren().size() > messageLimit) {
            messages.getChildren().remove(messages.getChildren().size() - 1);
        }
    }

    /** Rebuilds move controls for the current turn and available choices. */
    private void refreshMoves(Game game, List<Move> legalMoves) {
        moveButtons.getChildren().clear();
        Player player = game.getCurrentPlayer();
        Board board = game.getBoard();
        for (Move move : legalMoves) {
            int number = player.getPieces().indexOf(move.getPiece()) + 1;
            Square destination = board.getSquareAt(player.getColor(), move.getDestinationIndex());
            String target = destination instanceof HomeSquare
                    ? (move.getPiece().isFinished(board, player.getColor())
                        || move.getDestinationIndex() == board.getRoute(player.getColor()).size() - 1
                            ? "Finish" : "Home lane")
                    : "Square " + (destination.getId() + 1);
            String source = move.getPiece().isInCastle() ? "Castle" : "Board";
            String caption = player.getColor().name().substring(0, 1) + number
                    + "  " + source + " → " + target;
            Button button = Ui.button(caption, "secondary", () -> onMoveSelected.accept(move));
            button.setWrapText(true);
            button.setMaxWidth(Double.MAX_VALUE);
            button.setAlignment(Pos.CENTER_LEFT);
            button.getStyleClass().add("move-button");
            moveButtons.getChildren().add(button);
        }
        if (legalMoves.isEmpty()) {
            moveButtons.getChildren().add(Ui.label(
                    game.isFinished() ? "Game complete." : "Roll the dice to see available moves.", "muted"));
        }
    }

    /** Updates player progress and identifies the active player. */
    private void refreshPlayers(Game game) {
        playerRows.getChildren().clear();
        List<HBox> rows = new ArrayList<>();
        for (Player player : game.getPlayers()) {
            Circle marker = new Circle(6, Color.web(BoardView.hex(player.getColor())));
            Label name = Ui.label(player.getName(), "body");
            long finishedPieces = player.getPieces().stream()
                    .filter(piece -> piece.isFinished(game.getBoard(), player.getColor())).count();
            int rankIndex = game.getFinishingOrder().indexOf(player);
            String status = rankIndex >= 0 ? "Rank " + (rankIndex + 1)
                    : finishedPieces + "/" + player.getPieces().size() + " home";
            Label progress = Ui.label(status, "muted");
            HBox row = new HBox(8, marker, name, progress);
            row.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(name, Priority.ALWAYS);
            name.setMaxWidth(Double.MAX_VALUE);
            if (!game.isFinished() && player == game.getCurrentPlayer()) {
                name.setStyle("-fx-text-fill: " + BoardView.hex(player.getColor())
                        + "; -fx-font-weight: bold;");
            }
            rows.add(row);
        }
        if (compactLayout == Boolean.TRUE) {
            // Compact: two players per line, each taking half the width.
            for (int index = 0; index < rows.size(); index += 2) {
                HBox pair = new HBox(10);
                for (HBox row : rows.subList(index, Math.min(index + 2, rows.size()))) {
                    row.setPrefWidth(0);
                    row.setMaxWidth(Double.MAX_VALUE);
                    HBox.setHgrow(row, Priority.ALWAYS);
                    pair.getChildren().add(row);
                }
                playerRows.getChildren().add(pair);
            }
        } else {
            playerRows.getChildren().addAll(rows);
        }
    }

    /** Keep separate turn and dice cards at both densities. */
    private void applyDensity(boolean compact) {
        if (compactLayout != null && compactLayout == compact) return;
        compactLayout = compact;
        for (Label label : List.of(diceHeading, diceHint)) {
            label.setManaged(!compact);
            label.setVisible(!compact);
        }
        if (compact) {
            root.getStyleClass().add("game-compact");
            root.setPadding(new Insets(8, 12, 10, 12));
            toolbar.setPadding(new Insets(0, 0, 8, 0));
            messageLimit = 3;
        } else {
            root.getStyleClass().remove("game-compact");
            root.setPadding(new Insets(12, 16, 16, 16));
            toolbar.setPadding(new Insets(0, 0, 12, 0));
            messageLimit = 4;
        }
        trimMessages();
        if (lastGame != null) {
            refreshPlayers(lastGame);
        }
    }

    /** Places the controls below the board in narrow windows and beside it otherwise. */
    private void arrangePanels(boolean narrow) {
        if (narrowLayout != null && narrowLayout == narrow) return;
        narrowLayout = narrow;
        body.setRight(null);
        body.setBottom(null);
        if (narrow) {
            diceRow.getChildren().remove(rollSummary);
            diceCard.getChildren().add(2, rollSummary);
            // Keep Roll visible beside the turn card even at the minimum window height.
            sidePanel.getChildren().removeAll(turnCard, diceCard);
            turnCard.setPrefWidth(320);
            diceCard.setPrefWidth(250);
            narrowControls.getChildren().setAll(turnCard, diceCard);
            sidePanel.getChildren().add(1, narrowControls);
            sideScroll.setPrefWidth(-1);
            // Reserve space for the toolbar, board minimum and legend on short windows.
            sideScroll.prefHeightProperty().bind(Bindings.min(240, root.heightProperty().subtract(326)));
            sideScroll.setMinHeight(120);
            sideScroll.setMaxWidth(Double.MAX_VALUE);
            BorderPane.setMargin(sideScroll, new Insets(16, 0, 0, 0));
            body.setBottom(sideScroll);
        } else {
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

    private static String title(String text) {
        return text.substring(0, 1) + text.substring(1).toLowerCase(Locale.ROOT);
    }
}
