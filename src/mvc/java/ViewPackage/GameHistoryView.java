package ViewPackage;

import ModelPackage.Difficulty;
import ModelPackage.GameRecord;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/** Displays completed games supplied by the navigator (FR-UI-07, FR-HIS-03, FR-NAV-03). */
public final class GameHistoryView {
    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss", Locale.ROOT);
    private static final List<String> RANK_HEADERS = List.of("1st place", "2nd place", "3rd place", "4th place");

    private final VBox root;

    /**
     * Creates a history screen for the completed game records supplied by the navigator.
     *
     * @param records saved game records to display, or an empty list when there is no history
     * @param onBack action invoked when the user selects Back to Menu
     */
    public GameHistoryView(List<GameRecord> records, Runnable onBack) {
        TableView<GameRecord> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(Ui.label("No completed games yet.", "muted"));
        table.getColumns().add(column("Date and time", 176, 185,
                record -> TIMESTAMP_FORMAT.format(record.getTimestamp())));
        table.getColumns().add(column("Difficulty", 78, 96, record -> difficultyLabel(record.getDifficulty())));
        for (int index = 0; index < RANK_HEADERS.size(); index++) {
            int rank = index;
            table.getColumns().add(column(RANK_HEADERS.get(index), 74, 126,
                    record -> playerAtRank(record.getRankedPlayerNames(), rank)));
        }
        TableColumn<GameRecord, String> duration = column("Duration", 92, 100,
                record -> formatDuration(record.getDurationSeconds()));
        // A textual sort would put a 100-hour game before a 20-hour game.
        duration.setSortable(false);
        table.getColumns().add(duration);
        table.getItems().setAll(records);
        VBox.setVgrow(table, Priority.ALWAYS);

        root = new VBox(14, Ui.label("Game History", "h1"),
                Ui.button("Back to Menu", "secondary", onBack), table);
        root.setPadding(new Insets(24));
    }

    /** {@return root node of this screen} */
    public Parent getRoot() {
        return root;
    }

    /**
     * Builds a history column using the supplied record formatter.
     *
     * @param title heading shown to the user
     * @param minWidth minimum column width in pixels
     * @param preferredWidth initial column width in pixels
     * @param value extractor for the text in each row
     * @return history column with a formatted cell for each record
     */
    private static TableColumn<GameRecord, String> column(
            String title, double minWidth, double preferredWidth, Function<GameRecord, String> value) {
        TableColumn<GameRecord, String> column = new TableColumn<>(title);
        column.setMinWidth(minWidth);
        column.setPrefWidth(preferredWidth);
        column.setReorderable(false);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        column.setCellFactory(ignored -> new TableCell<>() {
            private final Label content = Ui.label("", "body");

            {
                setAlignment(Pos.CENTER_LEFT);
                content.maxWidthProperty().bind(widthProperty().subtract(16));
            }

            /**
             * Refreshes a reused cell and clears content when the row is empty.
             *
             * @param text formatted cell text
             * @param empty whether this table cell has no row
             */
            @Override
            protected void updateItem(String text, boolean empty) {
                super.updateItem(text, empty);
                content.setText(text);
                setGraphic(empty ? null : content);
            }
        });
        return column;
    }

    /**
     * Looks up the name for a ranking column.
     *
     * @param names player names in finishing order
     * @param rank zero-based position in the ranking
     * @return name at this place, or an empty string for an unused rank
     */
    private static String playerAtRank(List<String> names, int rank) {
        return rank < names.size() ? names.get(rank) : "";
    }

    /**
     * Formats a difficulty for the history table.
     *
     * @param difficulty recorded game difficulty
     * @return readable level name
     */
    private static String difficultyLabel(Difficulty difficulty) {
        String name = difficulty.name();
        return name.substring(0, 1) + name.substring(1).toLowerCase(Locale.ROOT);
    }

    /**
     * Formats the full elapsed time without wrapping at midnight.
     *
     * @param seconds elapsed game time in seconds
     * @return duration formatted in hours, minutes and seconds
     */
    private static String formatDuration(long seconds) {
        return String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }
}
