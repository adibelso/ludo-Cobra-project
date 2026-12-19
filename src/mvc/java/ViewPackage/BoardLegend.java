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
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

/** A keyboard-accessible key for the current board, kept intact across turn refreshes. */
final class BoardLegend extends TitledPane {
    private final GridPane entries = new GridPane();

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

    /** Build the two columns once per game, omitting types absent from this difficulty. */
    void showBoard(Game game) {
        DifficultyConfig config = DifficultyConfig.forDifficulty(game.getDifficulty());
        String level = game.getDifficulty().name();
        setText("Board legend · " + level.charAt(0) + level.substring(1).toLowerCase(Locale.ROOT));
        entries.getChildren().clear();
        long starts = game.getBoard().getAllSquares().stream().filter(StartSquare.class::isInstance).count();
        add(symbol("#", "start"), "Start · " + starts);
        add(symbol("★", "safe"), "Safe · " + config.getSafeSquareCount());
        add(symbol("→", "arrow"), "Arrow · " + config.getArrowSquareCount());
        add(symbol("", "lane"), "Home lane · " + config.getHomePathLength());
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
        add(symbol("◆", "finish"), "Finish");
        add(symbol("1", "movable"), "Movable piece");
        add(symbol("", "destination"), "Possible landing");
        add(symbol("", "block"), "Double block");
        for (int i = 0; i < config.getTrackCount(); i++) {
            add(trackIcon(i, config.getTrackCount()), "Route " + config.getTrackLengths().get(i));
        }
    }

    private void add(Node icon, String description) {
        Label caption = new Label(description);
        caption.setWrapText(true);
        HBox item = new HBox(8, icon, caption);
        item.setAlignment(Pos.CENTER_LEFT);
        int index = entries.getChildren().size();
        entries.add(item, index % 2, index / 2);
    }

    private static Label symbol(String glyph, String style) {
        Label icon = new Label(glyph);
        icon.getStyleClass().addAll("legend-symbol", style);
        return icon;
    }

    /** Highlight the relative position of this track among the configured concentric tracks. */
    private static StackPane trackIcon(int selected, int count) {
        StackPane icon = new StackPane();
        icon.getStyleClass().add("track-icon");
        for (int i = 0; i < count; i++) {
            int size = 16 - 5 * (count - i - 1);
            Rectangle ring = new Rectangle(size, size, Color.TRANSPARENT);
            ring.setArcWidth(4);
            ring.setArcHeight(4);
            ring.setStroke(Color.web(i == selected ? "#BC92F7" : "#4C3A6A"));
            ring.setStrokeWidth(i == selected ? 2 : 1);
            icon.getChildren().add(ring);
        }
        return icon;
    }
}
