package ViewPackage;

import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;

/** FR-UI-01 / FR-NAV-01: HTML prototype's hero and How to play card. */
public final class MainMenuView {
    /**
     * Below this window height the screen uses its compact layout (FR-UI-11);
     * the full menu needs about 890 px, so taller windows never scroll either.
     */
    private static final double COMPACT_HEIGHT = 900;

    private final ScrollPane root;
    private final ImageView logo = Ui.logo("/images/cobra-logo.png", 300);
    private final Label title = Ui.label("Ludo", "display");
    private final VBox hero = new VBox(18);
    private final VBox actions = new VBox(10);
    private final VBox instructions;

    /**
     * Builds the launch screen and connects its five navigation actions.
     *
     * @param newGame opens game setup
     * @param rules opens the game rules
     * @param history opens the completed games table
     * @param administration opens administrator login
     * @param exit requests application exit
     */
    public MainMenuView(Runnable newGame, Runnable rules, Runnable history,
                        Runnable administration, Runnable exit) {
        hero.getChildren().addAll(logo, title,
            Ui.label("Classic Ludo for 2–4 players sharing one computer. The Medium and Hard boards add bigger routes, Software Engineering questions and surprise squares.", "lead"));
        actions.setMaxWidth(320);
        actions.getChildren().addAll(Ui.button("▶  New Game", "primary", newGame),
            Ui.button("☰  Game History", "secondary", history),
            Ui.button("Admin Login", "secondary", administration),
            Ui.button("Game Rules", "secondary", rules), Ui.button("Exit", "secondary", exit));
        actions.getChildren().forEach(node -> ((Button) node).setMaxWidth(Double.MAX_VALUE));
        hero.getChildren().add(actions);
        instructions = Ui.card(Ui.label("How to play", "h2"));
        String[] steps = {
            "Tap the dice to roll them. Pieces that can move are highlighted.",
            "Click a highlighted piece, or its button in the side panel, to move it.",
            "A 6 can release a piece and earns another roll. The third consecutive normal 6 is cancelled. Surprise rolls do not count.",
            "Land on a lone opponent to send it back to its castle. Star, start, surprise and home-lane squares are protected.",
            "Medium and Hard add a second die N: on shared routes you move M = S × (N − 1). In the home lane you move S.",
            "Question squares ask a course question; surprise squares trigger an event.",
            "Bring all four pieces to the center. The game ends when only one player is left."
        };
        for (int i=0; i<steps.length; i++) {
            HBox row = new HBox(10, Ui.label((i+1)+".", "step"), Ui.label(steps[i], "body"));
            HBox.setHgrow(row.getChildren().get(1), Priority.ALWAYS); instructions.getChildren().add(row);
        }
        GridPane columns = new GridPane(); columns.setHgap(28); columns.setVgap(28);
        ColumnConstraints left = new ColumnConstraints(), right = new ColumnConstraints();
        left.setPercentWidth(55); right.setPercentWidth(45);
        columns.getColumnConstraints().addAll(left, right);
        columns.add(hero,0,0); columns.add(instructions,1,0);
        GridPane.setValignment(instructions, javafx.geometry.VPos.TOP);
        hero.setMinWidth(0); instructions.setMinWidth(0);
        columns.widthProperty().addListener((o, old, width) -> {
            boolean narrow=width.doubleValue()<900;
            left.setPercentWidth(narrow?100:55); right.setPercentWidth(narrow?0:45);
            GridPane.setColumnIndex(instructions,narrow?0:1);
            GridPane.setRowIndex(instructions,narrow?1:0);
        });
        VBox wrapper = new VBox(columns); wrapper.setMaxWidth(1120); wrapper.getStyleClass().add("home-wrap");
        StackPane centered = new StackPane(wrapper); centered.setAlignment(Pos.TOP_CENTER);
        // The scroll bar remains only as a fallback for windows smaller than 1024x600.
        root = Ui.scroll(centered);
        root.heightProperty().addListener((o, old, height) -> fitHeight(height.doubleValue()));
    }

    /** {@return root node of this screen} */
    public Parent getRoot() { return root; }

    /**
     * FR-UI-11: scales the logo, title and spacing with the window height so all
     * menu buttons stay visible without scrolling down to a 1024x600 window.
     *
     * @param height available height in pixels
     */
    private void fitHeight(double height) {
        if (height <= 0) return;
        boolean compact = height < COMPACT_HEIGHT;
        if (compact) {
            if (!root.getStyleClass().contains("menu-compact")) root.getStyleClass().add("menu-compact");
            logo.setFitWidth(0);
            logo.setFitHeight(clamp(height * 0.25, 80, 377));
            title.setStyle("-fx-font-size: " + Math.round(clamp(height * 0.07, 36, 64)) + "px;");
            hero.setSpacing(clamp(height * 0.012, 6, 18));
            actions.setSpacing(clamp(height * 0.01, 5, 10));
            instructions.setSpacing(clamp(height * 0.012, 6, 14));
        } else {
            root.getStyleClass().remove("menu-compact");
            logo.setFitHeight(0);
            logo.setFitWidth(300);
            title.setStyle("");
            hero.setSpacing(18);
            actions.setSpacing(10);
            instructions.setSpacing(14);
        }
    }

    /**
     * Keeps the requested size within the responsive layout bounds.
     *
     * @param value proposed layout measurement
     * @param min lower bound
     * @param max upper bound
     * @return input limited to the inclusive bounds
     */
    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
