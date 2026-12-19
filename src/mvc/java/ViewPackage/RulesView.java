package ViewPackage;

import javafx.geometry.Rectangle2D;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;

/** FR-UI-08. Rule text and board parameters from the supplied prototype. */
public final class RulesView {
    /**
     * Displays the rules for the supplied owner window.
     *
     * @param owner window that owns the dialog
     */
    public static void show(javafx.stage.Window owner) {
        Dialog<Void> dialog = new Dialog<>(); dialog.initOwner(owner); dialog.setTitle("Game Rules");
        VBox content = new VBox(16, Ui.label("Rules", "h1"));
        GridPane table = new GridPane(); table.getStyleClass().add("rules-table");
        String[][] cells = {
            {"Level", "Routes", "Safe", "Arrows", "Questions", "Surprises", "Dice"},
            {"Easy", "52", "4", "4", "—", "—", "Regular S"},
            {"Medium", "52 + 64", "8", "8", "6 (2 per level)", "2", "S + Boost N (1–3)"},
            {"Hard", "52 + 64 + 72", "12", "12", "9 (3 per level)", "3", "S + UltraBoost N (1–6)"}
        };
        for(int r=0;r<cells.length;r++) for(int c=0;c<cells[r].length;c++)
            table.add(Ui.label(cells[r][c], r==0?"table-heading":"rules-table-cell"),c,r);
        content.getChildren().add(table);
        String[] rules = {
            "Each player has four pieces and a 6-square home lane. Pieces move clockwise.",
            "Medium and Hard: on shared routes a piece moves M = S × (N − 1). In the home lane it moves S. A piece leaves the castle only on S = 6 and lands on its start square.",
            "A 6 earns another roll even if you cannot move. The third consecutive 6 on normal rolls is cancelled and ends the turn. Earlier moves stand.",
            "A surprise roll uses the steps and UltraBoost dice. A 6 still earns another roll. Surprise rolls neither count toward nor reset the sequence of normal sixes.",
            "Lose Next Turn cancels any pending bonus from a 6 and skips your next turn.",
            "Your own arrow sends your piece to the next inner route.",
            "Landing on a lone opponent on an unprotected square sends it to its castle. Safe, start, surprise and home-lane squares are protected. Question squares are not.",
            "Two or more pieces of the same color on a shared track square form a double block: opponents cannot pass or land there.",
            "Questions: Easy ±1, Medium ±2, Hard ±3 squares for a correct or wrong answer.",
            "Finishing needs an exact count unless a surprise sends the piece straight home. The game ends when all players but one have finished."
        };
        for(String rule:rules) content.getChildren().add(Ui.label("•  "+rule,"body"));
        content.getStyleClass().add("rules-content");
        ScrollPane scroll = Ui.scroll(content);
        // FR-UI-11: fit small or scaled screens; 160/200 px leave room for the title and buttons.
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        scroll.setPrefViewportWidth(Math.min(850, screen.getWidth() - 160));
        scroll.setPrefViewportHeight(Math.min(560, screen.getHeight() - 200));
        dialog.getDialogPane().setContent(scroll);
        dialog.getDialogPane().getButtonTypes().add(new ButtonType("Close", ButtonBar.ButtonData.CANCEL_CLOSE));
        dialog.getDialogPane().getStylesheets().add(RulesView.class.getResource("/styles/cobra.css").toExternalForm());
        dialog.setResizable(true); dialog.showAndWait();
    }
}
