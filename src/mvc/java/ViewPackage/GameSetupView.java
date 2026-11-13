package ViewPackage;

import ModelPackage.Difficulty;
import ModelPackage.PlayerColor;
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
    private final ToggleGroup countGroup = new ToggleGroup();
    private final ToggleGroup difficultyGroup = new ToggleGroup();
    private final List<TextField> names = new ArrayList<>();
    private final List<ComboBox<PlayerColor>> colors = new ArrayList<>();
    private final List<Label> errors = new ArrayList<>();
    private final VBox playerRows = new VBox(12);
    private final Label summary = Ui.label("", "error-summary");
    private int playerCount = 2;
    private boolean updatingColors;

    public GameSetupView(Runnable onBack, Runnable onStart) {
        HBox counts = new HBox();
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
            button.setMinHeight(170);
            button.setPrefHeight(170);
            button.setMaxHeight(170);
            button.setMinWidth(0);
            button.setPrefWidth(220);
            button.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(button, Priority.ALWAYS);
            button.setOnAction(event -> button.setSelected(true));
            levels.getChildren().add(button);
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
                @Override public String toString(PlayerColor value) {
                    return value == null ? "" : title(value.name());
                }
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
        VBox form = Ui.card(
            Ui.label("Number of players", "h3"), counts,
            Ui.label("Difficulty", "h3"), levels,
            Ui.label("Players", "h3"), playerRows, summary, actions);
        form.setSpacing(20);

        VBox page = new VBox(16,
            Ui.label("STEP 1 OF 1", "eyebrow"),
            Ui.label("New game", "h1"),
            Ui.label("Choose the number of players and the difficulty, give each player a name and a different color, then press Start game.", "muted"),
            form);
        page.setMaxWidth(760);
        page.getStyleClass().add("setup-wrap");
        StackPane centered = new StackPane(page);
        centered.setAlignment(Pos.TOP_CENTER);
        root = Ui.scroll(centered);
    }

    public Parent getRoot() { return root; }

    public int getPlayerCount() { return playerCount; }

    public Difficulty getSelectedDifficulty() {
        return (Difficulty) difficultyGroup.getSelectedToggle().getUserData();
    }

    /** Returns a new map in Player 1, Player 2, ... order. */
    public Map<PlayerColor, String> getPlayerNamesByColor() {
        Map<PlayerColor, String> selections = new LinkedHashMap<>();
        for (int index = 0; index < playerCount; index++) {
            selections.put(colors.get(index).getValue(), names.get(index).getText());
        }
        return selections;
    }

    /** The controller supplies error messages keyed by zero-based player row. */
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

    private void rebuildPlayerRows() {
        // Detach controls before reusing them in newly constructed rows.
        for (var rowNode : playerRows.getChildren()) {
            HBox oldRow = (HBox) rowNode;
            for (var child : oldRow.getChildren()) {
                if (child instanceof VBox box) box.getChildren().clear();
            }
        }
        playerRows.getChildren().clear();
        for (int index = 0; index < playerCount; index++) {
            VBox name = new VBox(5,
                Ui.label("Name", "field-label"), names.get(index), errors.get(index));
            VBox color = new VBox(5, Ui.label("Color", "field-label"), colors.get(index));
            color.setPrefWidth(150);
            HBox row = new HBox(16,
                Ui.label("Player " + (index + 1), "h3"), name, color);
            row.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(name, Priority.ALWAYS);
            playerRows.getChildren().add(row);
        }
        clearErrors();
        refreshColorChoices();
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

    private static String title(String value) {
        return value.substring(0, 1) + value.substring(1).toLowerCase(Locale.ROOT);
    }

    private static String description(Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> "52-square route. No questions or surprises. Regular die only.";
            case MEDIUM -> "Adds a 64-square route, 6 question squares, 2 surprises and a Boost die (1–3).";
            case HARD -> "Adds a 72-square route as well, 9 questions, 3 surprises and an UltraBoost die (1–6).";
        };
    }
}
