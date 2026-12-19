package ViewPackage;

import java.util.Locale;

import ModelPackage.Difficulty;
import ModelPackage.DifficultyConfig;
import ModelPackage.Game;
import ModelPackage.StartSquare;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

/** A keyboard-accessible key for the current board, kept intact across turn refreshes. */
final class BoardLegend extends TitledPane {
    private final GridPane entries = new GridPane();

    /** Creates the collapsible key for the current board. */
    BoardLegend() {
        getStyleClass().add("board-legend");
        setAnimated(false);
        setExpanded(false);
        entries.setHgap(12);
        entries.getStyleClass().add("legend-entries");
        for (int i = 0; i < 2; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(50);
            entries.getColumnConstraints().add(column);
        }
        setContent(entries);
    }

    /**
     * Build the two columns once per game, omitting types absent from this difficulty.
     *
     * @param game game whose current state is being processed
     */
    void showBoard(Game game) {
        DifficultyConfig config = DifficultyConfig.forDifficulty(game.getDifficulty());
        String level = game.getDifficulty().name();
        setText("Board legend · " + level.charAt(0) + level.substring(1).toLowerCase(Locale.ROOT));
        entries.getChildren().clear();
        long starts = game.getBoard().getAllSquares().stream().filter(StartSquare.class::isInstance).count();
        add(symbol("#", "start"), "Start · " + starts);
        add(symbol("◆", "finish"), "Finish");
        add(symbol("→", "arrow"), "Arrow · " + config.getArrowSquareCount());
        add(symbol("★", "safe"), "Safe · " + config.getSafeSquareCount());
        add(symbol("", "movable"), "Movable piece");
        add(symbol("", "destination"), "Possible landing");
        Label block = symbol("", "block");
        block.setGraphic(new Group(new Circle(-3.5, 0, 2.5, Color.WHITE), new Circle(3.5, 0, 2.5, Color.WHITE)));
        add(block, "Double block");
        for (Difficulty difficulty : Difficulty.values()) {
            int count = config.getQuestionCount(difficulty);
            if (count == 0) continue;
            String name = difficulty.name().toLowerCase(Locale.ROOT);
            add(new Group(SpecialSquareIcon.question(difficulty, 20)),
                    Character.toUpperCase(name.charAt(0)) + name.substring(1) + " question · " + count);
        }
        if (config.getSurpriseSquareCount() > 0) {
            add(new Group(SpecialSquareIcon.surprise(20)), "Surprise · " + config.getSurpriseSquareCount());
        }
        add(symbol("", "lane"), "Home lane · " + config.getHomePathLength());
        // Fill down each column to keep the three question levels together.
        int rows = (entries.getChildren().size() + 1) / 2;
        for (int index = 0; index < entries.getChildren().size(); index++) {
            GridPane.setConstraints(entries.getChildren().get(index), index / rows, index % rows);
        }
    }

    /**
     * Places an icon and its explanation in the legend grid.
     *
     * @param icon node illustrating the board feature
     * @param description explanation beside the legend symbol
     */
    private void add(Node icon, String description) {
        Label caption = new Label(description);
        caption.setWrapText(true);
        HBox item = new HBox(8, icon, caption);
        item.setAlignment(Pos.CENTER_LEFT);
        entries.getChildren().add(item);
    }

    /**
     * Creates a marker for one row of the board key.
     *
     * @param glyph character identifying the square type
     * @param style CSS class to apply
     * @return styled legend marker
     */
    private static Label symbol(String glyph, String style) {
        Label icon = new Label(glyph);
        icon.getStyleClass().addAll("legend-symbol", style);
        return icon;
    }
}
