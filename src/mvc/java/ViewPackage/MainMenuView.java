package ViewPackage;

import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/** FR-UI-01 / FR-NAV-01: HTML prototype's hero and How to play card. */
public final class MainMenuView {
    private final ScrollPane root;
    public MainMenuView(Runnable newGame, Runnable rules, Runnable history,
                        Runnable administration, Runnable exit) {
        VBox hero = new VBox(18);
        hero.getChildren().addAll(Ui.logo("/images/cobra-logo.png", 300),
            Ui.label("Ludo", "display"),
            Ui.label("Classic Ludo for 2–4 players sharing one computer. The Medium and Hard boards add bigger routes, Software Engineering questions and surprise squares.", "lead"));
        VBox actions = new VBox(10);
        actions.setMaxWidth(320);
        actions.getChildren().addAll(Ui.button("▶  New Game", "primary", newGame),
            Ui.button("☰  Game History", "secondary", history),
            Ui.button("Admin Login", "secondary", administration),
            Ui.button("Game Rules", "secondary", rules), Ui.button("Exit", "secondary", exit));
        actions.getChildren().forEach(node -> ((Button) node).setMaxWidth(Double.MAX_VALUE));
        hero.getChildren().add(actions);
        VBox instructions = Ui.card(Ui.label("How to play", "h2"));
        String[] steps = {
            "Tap the dice to roll them. Pieces that can move are highlighted.",
            "Click a highlighted piece, or its button in the side panel, to move it.",
            "A 6 lets a piece leave its castle and gives another roll, up to 2 extra rolls in a row. A third 6 in a row is cancelled.",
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
        root = Ui.scroll(centered);
    }
    public Parent getRoot() { return root; }
}
