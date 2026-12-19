package ViewPackage;

import ModelPackage.Difficulty;
import ModelPackage.PlayerColor;
import javafx.beans.binding.Bindings;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * FR-UI-02: presents the setup form using the HTML prototype's layout.
 * Reads existing Model enums but does not create or modify Model objects.
 * The controller receives the Start callback and reads the selected values.
 */
public final class GameSetupView {
    private final ScrollPane root;
    private DiceSound pendingSound;
    private final ToggleGroup countGroup = new ToggleGroup();
    private final ToggleGroup difficultyGroup = new ToggleGroup();
    private final List<TextField> names = new ArrayList<>();
    private final List<ComboBox<PlayerColor>> colors = new ArrayList<>();
    private final List<Label> errors = new ArrayList<>();
    private final VBox playerRows = new VBox(12);
    private final Label summary = Ui.label("", "error-summary");
    private int playerCount = 2;
    private boolean updatingColors;

    /**
     * Below this window height the screen uses its compact layout (FR-UI-11);
     * the full four-player form needs about 990 px, so taller windows never scroll either.
     */
    private static final double COMPACT_HEIGHT = 1000;
    private final HBox counts = new HBox();
    private final Label countHeading = Ui.label("Number of players", "h3");
    private final HBox countRow = new HBox(16);
    private final Label stepLabel = Ui.label("STEP 1 OF 1", "eyebrow");
    private final List<ToggleButton> levelButtons = new ArrayList<>();
    private final List<Label> fieldLabels = new ArrayList<>();
    private VBox form;
    private VBox page;
    private Boolean compactLayout;

    /**
     * Builds the player and difficulty form with validation callbacks.
     *
     * @param onBack returns to the main menu
     * @param onStart requests validation and game creation
     */
    public GameSetupView(Runnable onBack, Runnable onStart) {
        counts.getStyleClass().add("seg");
        for (int count = 2; count <= 4; count++) {
            final int selectedCount = count;
            ToggleButton button = new ToggleButton(count + " players");
            button.setToggleGroup(countGroup);
            button.setSelected(count == 2);
            button.setOnAction(event -> {
                button.setSelected(true);
                playerCount = selectedCount;
                reconcileColors();
                rebuildPlayerRows();
            });
            counts.getChildren().add(button);
        }

        HBox levels = new HBox(10);
        levels.setFillHeight(false);
        for (Difficulty difficulty : Difficulty.values()) {
            ToggleButton button = new ToggleButton();
            button.setUserData(difficulty);
            button.setToggleGroup(difficultyGroup);
            button.setSelected(difficulty == Difficulty.EASY);
            button.getStyleClass().add("level-card");
            VBox graphic = new VBox(8,
                Ui.label(title(difficulty.name()), "h2"),
                Ui.label(description(difficulty), "muted"));
            graphic.setPrefWidth(180);
            button.setGraphic(graphic);
            button.setMinWidth(0);
            button.setPrefWidth(220);
            button.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(button, Priority.ALWAYS);
            button.setOnAction(event -> button.setSelected(true));
            levels.getChildren().add(button);
            levelButtons.add(button);
        }

        String[] initialNames = {"Noa", "Itay", "Maya", "Liam"};
        PlayerColor[] initialColors = {
            PlayerColor.RED, PlayerColor.BLUE,
            PlayerColor.GREEN, PlayerColor.YELLOW
        };
        for (int index = 0; index < 4; index++) {
            TextField name = new TextField(initialNames[index]);
            name.setPromptText("e.g. Dana");
            name.setAccessibleText("Player " + (index + 1) + " name");
            name.setTextFormatter(new TextFormatter<String>(change -> {
                String text = change.getControlNewText();
                return text.codePointCount(0, text.length()) <= 15 ? change : null;
            }));
            names.add(name);

            ComboBox<PlayerColor> color = new ComboBox<>();
            color.setValue(initialColors[index]);
            color.setMaxWidth(Double.MAX_VALUE);
            color.setAccessibleText("Player " + (index + 1) + " color");
            color.setConverter(new StringConverter<>() {
                /**
                 * Formats the selected colour for the dropdown.
                 *
                 * @param value selected colour
                 * @return readable colour name, or an empty label for no selection
                 */
                @Override public String toString(PlayerColor value) {
                    return value == null ? "" : title(value.name());
                }
                /**
                 * Parses a colour name independently of the system locale.
                 *
                 * @param text colour name to parse
                 * @return player colour matching the supplied caption
                 */
                @Override public PlayerColor fromString(String text) {
                    return PlayerColor.valueOf(text.toUpperCase(Locale.ROOT));
                }
            });
            colors.add(color);
            color.valueProperty().addListener((observable, oldValue, value) -> refreshColorChoices());

            Label error = Ui.label("", "error");
            error.setManaged(false);
            error.setVisible(false);
            errors.add(error);
        }
        rebuildPlayerRows();
        summary.setManaged(false);
        summary.setVisible(false);

        HBox actions = new HBox(10,
            Ui.button("Back to Menu", "secondary", onBack),
            Ui.button("Start game", "primary", onStart));
        actions.setAlignment(Pos.CENTER_RIGHT);
        countRow.setAlignment(Pos.CENTER_LEFT);
        form = Ui.card(
            countHeading, counts,
            Ui.label("Difficulty", "h3"), levels,
            Ui.label("Players", "h3"), playerRows, summary, actions);
        form.setSpacing(20);

        page = new VBox(16,
            stepLabel,
            Ui.label("New game", "h1"),
            Ui.label("Choose the number of players and the difficulty, give each player a name and a different color, then press Start game.", "muted"),
            form);
        page.setMaxWidth(760);
        page.getStyleClass().add("setup-wrap");
        StackPane centered = new StackPane(page);
        centered.setAlignment(Pos.TOP_CENTER);
        // The scroll bar remains only as a fallback for windows smaller than 1024x600.
        root = Ui.scroll(centered);
        root.sceneProperty().addListener((observable, previous, scene) -> {
            if (scene != null) {
                pendingSound = new DiceSound();
                pendingSound.prepare();
            } else if (pendingSound != null) {
                pendingSound.close();
                pendingSound = null;
            }
        });
        root.heightProperty().addListener((observable, oldHeight, height) ->
                applyDensity(height.doubleValue() > 0 && height.doubleValue() < COMPACT_HEIGHT));
        applyDensity(false);
    }

    /** {@return the prepared output, transferring ownership to the new game} */
    DiceSound takeSound() {
        DiceSound sound = pendingSound;
        pendingSound = null;
        return sound == null ? new DiceSound() : sound;
    }

    /** {@return root node of this screen} */
    public Parent getRoot() { return root; }

    /**
     * FR-UI-11: below {@link #COMPACT_HEIGHT} the form puts the player count beside its
     * heading, shortens the difficulty cards, hides the Name/Color captions and tightens
     * spacing, so four players and Start game fit a 1280x680 or 1024x600 window.
     *
     * @param compact whether to use tighter vertical spacing
     */
    private void applyDensity(boolean compact) {
        if (compactLayout != null && compactLayout == compact) return;
        compactLayout = compact;

        countRow.getChildren().clear();
        if (compact) {
            root.getStyleClass().add("setup-compact");
            int index = form.getChildren().indexOf(countHeading);
            if (index >= 0) {
                form.getChildren().removeAll(countHeading, counts);
                countRow.getChildren().addAll(countHeading, counts);
                form.getChildren().add(index, countRow);
            }
        } else {
            root.getStyleClass().remove("setup-compact");
            int index = form.getChildren().indexOf(countRow);
            if (index >= 0) {
                form.getChildren().set(index, countHeading);
                form.getChildren().add(index + 1, counts);
            }
        }
        double levelHeight = compact ? 96 : 170;
        for (ToggleButton button : levelButtons) {
            button.setMinHeight(levelHeight);
            button.setPrefHeight(levelHeight);
            button.setMaxHeight(levelHeight);
        }
        form.setSpacing(compact ? 10 : 20);
        page.setSpacing(compact ? 8 : 16);
        stepLabel.setVisible(!compact);
        stepLabel.setManaged(!compact);
        playerRows.setSpacing(compact ? 8 : 12);
        for (Label label : fieldLabels) {
            label.setVisible(!compact);
            label.setManaged(!compact);
        }
    }

    /** {@return number of participating players} */
    public int getPlayerCount() { return playerCount; }

    /** {@return selected game difficulty} */
    public Difficulty getSelectedDifficulty() {
        return (Difficulty) difficultyGroup.getSelectedToggle().getUserData();
    }

    /**
     * Returns a new map in Player 1, Player 2, ... order.
     *
     * @return names keyed by colour in turn order
     */
    public Map<PlayerColor, String> getPlayerNamesByColor() {
        Map<PlayerColor, String> selections = new LinkedHashMap<>();
        for (int index = 0; index < playerCount; index++) {
            selections.put(colors.get(index).getValue(), names.get(index).getText());
        }
        return selections;
    }

    /**
     * The controller supplies error messages keyed by zero-based player row.
     *
     * @param messages validation messages keyed by player row
     */
    public void showErrors(Map<Integer, String> messages) {
        clearErrors();
        int firstInvalid = -1;
        for (var entry : messages.entrySet()) {
            int index = entry.getKey();
            if (index < 0 || index >= playerCount) continue;
            Label error = errors.get(index);
            error.setText(entry.getValue());
            error.setVisible(true);
            error.setManaged(true);
            names.get(index).getStyleClass().add("invalid");
            if (firstInvalid < 0) firstInvalid = index;
        }
        if (!messages.isEmpty()) {
            summary.setText("Fix the fields marked in red to start the game.");
            summary.setManaged(true);
            summary.setVisible(true);
            if (firstInvalid >= 0) names.get(firstInvalid).requestFocus();
        }
    }

    /** Removes validation messages from every player row. */
    public void clearErrors() {
        for (int index = 0; index < errors.size(); index++) {
            errors.get(index).setText("");
            errors.get(index).setVisible(false);
            errors.get(index).setManaged(false);
            names.get(index).getStyleClass().remove("invalid");
        }
        summary.setVisible(false);
        summary.setManaged(false);
    }

    /** Rebuilds the name and colour inputs for the selected player count. */
    private void rebuildPlayerRows() {
        // Detach controls before reusing them in newly constructed rows.
        for (var rowNode : playerRows.getChildren()) {
            HBox oldRow = (HBox) rowNode;
            for (var child : oldRow.getChildren()) {
                if (child instanceof VBox box) box.getChildren().clear();
            }
        }
        playerRows.getChildren().clear();
        fieldLabels.clear();
        boolean showCaptions = compactLayout != Boolean.TRUE;
        for (int index = 0; index < playerCount; index++) {
            Label nameCaption = Ui.label("Name", "field-label");
            Label colorCaption = Ui.label("Color", "field-label");
            for (Label caption : List.of(nameCaption, colorCaption)) {
                caption.setVisible(showCaptions);
                caption.setManaged(showCaptions);
                fieldLabels.add(caption);
            }
            VBox name = new VBox(5, nameCaption, names.get(index), errors.get(index));
            VBox color = new VBox(5, colorCaption, colors.get(index));
            color.setPrefWidth(150);
            Label player = Ui.label("Player " + (index + 1), "h3");
            player.setGraphic(colorIndicator(colors.get(index)));
            player.setGraphicTextGap(7);
            player.setMinWidth(Label.USE_PREF_SIZE);
            HBox row = new HBox(16, player, name, color);
            row.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(name, Priority.ALWAYS);
            playerRows.getChildren().add(row);
        }
        clearErrors();
        refreshColorChoices();
    }

    /**
     * Tracks the colour selected for a setup row.
     *
     * @param selector colour selector to observe
     * @return marker bound to the current player colour
     */
    private static StackPane colorIndicator(ComboBox<PlayerColor> selector) {
        Circle rim = new Circle(11.5, Color.web("#170F26"));
        rim.setStroke(Color.web("#645573"));
        rim.setStrokeWidth(1.5);
        Circle dot = new Circle(9);
        dot.fillProperty().bind(Bindings.createObjectBinding(() -> {
            PlayerColor selected = selector.getValue();
            return selected == null ? Color.TRANSPARENT : Color.web(BoardView.hex(selected));
        }, selector.valueProperty()));
        StackPane indicator = new StackPane(rim, dot);
        indicator.setMouseTransparent(true);
        return indicator;
    }

    /** Keeps previously hidden player rows from introducing duplicate colors. */
    private void reconcileColors() {
        updatingColors = true;
        try {
            List<PlayerColor> used = new ArrayList<>();
            for (int index = 0; index < playerCount; index++) {
                ComboBox<PlayerColor> box = colors.get(index);
                PlayerColor selected = box.getValue();
                if (selected == null || used.contains(selected)) {
                    for (PlayerColor candidate : PlayerColor.values()) {
                        if (!used.contains(candidate)) {
                            if (!box.getItems().contains(candidate)) box.getItems().add(candidate);
                            box.setValue(candidate);
                            selected = candidate;
                            break;
                        }
                    }
                }
                used.add(selected);
            }
        } finally {
            updatingColors = false;
        }
    }

    /** Updates available colours to prevent duplicate player selections. */
    private void refreshColorChoices() {
        if (updatingColors) return;
        updatingColors = true;
        try {
            for (int index = 0; index < playerCount; index++) {
                ComboBox<PlayerColor> box = colors.get(index);
                PlayerColor current = box.getValue();
                List<PlayerColor> available = new ArrayList<>();
                for (PlayerColor candidate : PlayerColor.values()) {
                    boolean usedByAnother = false;
                    for (int other = 0; other < playerCount; other++) {
                        if (other != index && colors.get(other).getValue() == candidate) {
                            usedByAnother = true;
                        }
                    }
                    if (!usedByAnother || candidate == current) available.add(candidate);
                }
                if (!box.getItems().equals(available)) {
                    box.getItems().setAll(available);
                    box.setValue(current);
                }
            }
        } finally {
            updatingColors = false;
        }
    }

    /**
     * Converts an internal name to a readable caption.
     *
     * @param value difficulty or colour name
     * @return display label with initial capital
     */
    private static String title(String value) {
        return value.substring(0, 1) + value.substring(1).toLowerCase(Locale.ROOT);
    }

    /**
     * Summarises the routes, dice and special squares for a level.
     *
     * @param difficulty selected game level
     * @return summary of the selected level's board and dice
     */
    private static String description(Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> "52-square route. No questions or surprises. Regular die only.";
            case MEDIUM -> "Adds a 64-square route, 6 question squares, 2 surprises and a Boost die (1–3).";
            case HARD -> "Adds a 72-square route as well, 9 questions, 3 surprises and an UltraBoost die (1–6).";
        };
    }
}
