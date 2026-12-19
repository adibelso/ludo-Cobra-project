package ViewPackage;

import ModelPackage.Game;
import ModelPackage.Player;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * FR-END-04 / FR-UI-06: displays the completed game's ranking, time and difficulty.
 * Receives elapsed time from the timer integration. Does not save history or
 * change the game state, and does not calculate or reorder the final ranking.
 */
public final class ResultsView {
    private final ScrollPane root;
    private final Label heading = Ui.label("Game complete", "h1");
    private final Label description = Ui.label("", "muted");
    private final Label elapsed = Ui.label("—", "h2");
    private final Label difficulty = Ui.label("", "h2");
    private final VBox ranking = new VBox(10);
    private final Button newGameButton;
    private final Button mainMenuButton;
    private final ImageView mark = Ui.logo("/images/cobra-mark.png", 72);
    private final VBox title;
    private final VBox page;
    private Boolean compactLayout;

    /** Below this window height the results use a compact layout (FR-UI-11); the full page needs about 770 px. */
    private static final double COMPACT_HEIGHT = 800;

    /**
     * Creates the results screen and connects its navigation actions.
     *
     * @param onNewGame opens the game setup screen
     * @param onMainMenu returns to the main menu
     * @param onViewHistory opens the saved game history
     */
    public ResultsView(Runnable onNewGame, Runnable onMainMenu, Runnable onViewHistory) {
        Objects.requireNonNull(onNewGame);
        Objects.requireNonNull(onMainMenu);
        Objects.requireNonNull(onViewHistory);

        title = new VBox(10,
                Ui.label("FINAL RESULTS", "eyebrow"), heading, description);

        VBox timeCard = Ui.card(Ui.label("GAME TIME", "eyebrow"), elapsed);
        VBox difficultyCard = Ui.card(Ui.label("DIFFICULTY", "eyebrow"), difficulty);
        HBox summary = new HBox(14, timeCard, difficultyCard);
        HBox.setHgrow(timeCard, Priority.ALWAYS);
        HBox.setHgrow(difficultyCard, Priority.ALWAYS);
        timeCard.setMaxWidth(Double.MAX_VALUE);
        difficultyCard.setMaxWidth(Double.MAX_VALUE);

        VBox rankingCard = Ui.card(Ui.label("Final ranking", "h2"), ranking);

        Button historyButton = Ui.button("View History", "secondary", onViewHistory);
        newGameButton = Ui.button("New Game", "primary", onNewGame);
        mainMenuButton = Ui.button("Back to Menu", "secondary", onMainMenu);

        FlowPane actions = new FlowPane(10, 10);
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.getChildren().addAll(historyButton, newGameButton, mainMenuButton);

        page = new VBox(22, mark, title, summary, rankingCard, actions);
        page.setMaxWidth(760);

        StackPane centered = new StackPane(page);
        centered.setAlignment(Pos.TOP_CENTER);
        // The scroll bar remains only as a fallback for windows smaller than 1024x600.
        root = Ui.scroll(centered);
        root.heightProperty().addListener((observable, oldHeight, height) ->
                applyDensity(height.doubleValue() > 0 && height.doubleValue() < COMPACT_HEIGHT));
        applyDensity(false);
    }

    /**
     * FR-UI-11: hides the logo mark and tightens spacing so four ranked players fit a 1024x600 window.
     *
     * @param compact whether to use tighter vertical spacing
     */
    private void applyDensity(boolean compact) {
        if (compactLayout != null && compactLayout == compact) return;
        compactLayout = compact;
        if (compact) {
            root.getStyleClass().add("results-compact");
        } else {
            root.getStyleClass().remove("results-compact");
        }
        mark.setVisible(!compact);
        mark.setManaged(!compact);
        page.setSpacing(compact ? 10 : 22);
        page.setPadding(compact ? new Insets(10, 16, 10, 16) : new Insets(28, 16, 32, 16));
        title.setSpacing(compact ? 4 : 10);
        ranking.setSpacing(compact ? 6 : 10);
    }

    /** {@return root node of this screen} */
    public Parent getRoot() {
        return root;
    }

    /**
     * Pass the real timer value, or null while the timer integration is pending.
     *
     * @param game game whose current state is being processed
     * @param elapsedTime formatted game clock text
     */
    public void showResults(Game game, String elapsedTime) {
        Objects.requireNonNull(game);
        if (!game.isFinished()) {
            throw new IllegalArgumentException("Results require a completed game.");
        }

        List<Player> finalRanking = game.getFinishingOrder();
        if (finalRanking.isEmpty()) {
            throw new IllegalStateException("The completed game has no final ranking.");
        }

        Player winner = finalRanking.get(0);
        heading.setText(winner.getName() + " wins!");
        heading.setStyle("-fx-text-fill: " + BoardView.hex(winner.getColor()) + ";");
        description.setText("All players are ranked below in finishing order.");
        difficulty.setText(title(game.getDifficulty().name()));
        updateElapsedTime(elapsedTime);
        ranking.getChildren().clear();

        for (int index = 0; index < finalRanking.size(); index++) {
            Player player = finalRanking.get(index);
            Label rank = Ui.label(ordinal(index + 1), "h2");
            rank.setMinWidth(58);
            rank.setStyle("-fx-text-fill: #BC92F7;");

            Circle color = new Circle(8, Color.web(BoardView.hex(player.getColor())));
            Label name = Ui.label(player.getName(), "h3");
            name.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(name, Priority.ALWAYS);
            Label colorName = Ui.label(title(player.getColor().name()), "muted");

            HBox row = new HBox(12, rank, color, name, colorName);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(12));
            row.getStyleClass().add("result-row");
            row.setStyle("-fx-background-color: " + (index == 0 ? "#2D2149" : "#170F27")
                    + "; -fx-background-radius: 10;");
            ranking.getChildren().add(row);
        }
    }

    /**
     * Displays the final duration or a placeholder when unavailable.
     *
     * @param elapsedTime formatted game clock text
     */
    public void updateElapsedTime(String elapsedTime) {
        elapsed.setText(elapsedTime == null || elapsedTime.isBlank() ? "—" : elapsedTime);
    }

    /**
     * Converts an internal name to a readable caption.
     *
     * @param value value to display
     * @return display label with initial capital
     */
    private static String title(String value) {
        return value.substring(0, 1) + value.substring(1).toLowerCase(Locale.ROOT);
    }

    /**
     * Attaches an English suffix to a finishing place.
     *
     * @param rank one-based finishing position
     * @return ranking label with its English ordinal suffix
     */
    private static String ordinal(int rank) {
        return switch (rank) {
            case 1 -> "1st";
            case 2 -> "2nd";
            case 3 -> "3rd";
            default -> rank + "th";
        };
    }
}
