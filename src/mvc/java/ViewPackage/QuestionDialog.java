package ViewPackage;

import ModelPackage.Difficulty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

import java.util.List;
import java.util.Locale;

/**
 * FR-UI-04 / FR-QST-02: shows a question square's question to all players, lets the landing
 * piece’s owner select and confirm one answer (no time limit), then shows whether it was correct and
 * the correct answer. Presentation only; the Controller passes the choice to the Model.
 *
 * <p>Owner: Roni &middot; first needed in iteration 2.</p>
 */
public final class QuestionDialog {

    /** This utility exposes only static operations. */
    private QuestionDialog() {
    }

    /**
     * Asks the question and waits until the player confirms an answer. The dialog cannot be
     * closed without answering.
     *
     * @param owner      the game window that owns the dialog
     * @param playerName the player who must answer
     * @param level      level of the question
     * @param question   question text
     * @param answers    the answers in the order to display them
     * @return index of the confirmed answer in {@code answers}
     */
    public static int ask(Window owner, String playerName, Difficulty level, String question,
                          List<String> answers) {
        Dialog<Integer> dialog = create(owner, title(level) + " question for " + playerName);
        dialog.initStyle(StageStyle.UNDECORATED);
        // Consume native close requests before JavaFX can hide the window without a result.
        dialog.setOnShown(event -> dialog.getDialogPane().getScene().getWindow()
                .addEventFilter(WindowEvent.WINDOW_CLOSE_REQUEST, request -> request.consume()));
        dialog.getDialogPane().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) event.consume();
        });

        Label text = Ui.label(question, "h3");
        text.setWrapText(true);
        text.setMinHeight(Region.USE_PREF_SIZE); // FR-UI-04: show the whole text, wrapped
        Label hint = Ui.label("Choose one answer, then press Confirm. There is no time limit.", "muted");
        hint.setWrapText(true);
        hint.setMinHeight(Region.USE_PREF_SIZE); // FR-UI-04: show the whole text, wrapped

        ToggleGroup group = new ToggleGroup();
        VBox options = new VBox(8);
        for (int index = 0; index < answers.size(); index++) {
            ToggleButton option = new ToggleButton((char) ('A' + index) + ".  " + answers.get(index));
            option.setUserData(index);
            option.setToggleGroup(group);
            option.setWrapText(true);
            option.setMaxWidth(Double.MAX_VALUE);
            option.setAlignment(Pos.CENTER_LEFT);
            option.getStyleClass().add("answer-option");
            options.getChildren().add(option);
        }

        VBox content = new VBox(14, text, options, hint);
        content.setPadding(new Insets(12));
        content.setPrefWidth(520);
        dialog.getDialogPane().setContent(content);

        ButtonType confirm = new ButtonType("Confirm", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().add(confirm);
        Button confirmButton = (Button) dialog.getDialogPane().lookupButton(confirm);
        confirmButton.getStyleClass().add("primary");
        confirmButton.disableProperty().bind(group.selectedToggleProperty().isNull());

        dialog.setResultConverter(button -> button == confirm && group.getSelectedToggle() != null
                ? (Integer) group.getSelectedToggle().getUserData()
                : null);
        // FR-QST-02: an answer is required, so the dialog stays open until one is confirmed.
        dialog.setOnCloseRequest(event -> {
            if (dialog.getResult() == null) {
                event.consume();
            }
        });
        return dialog.showAndWait().orElseThrow();
    }

    /**
     * Shows whether the answer was correct and, in both cases, the correct answer (FR-UI-04).
     *
     * @param owner         the game window that owns the dialog
     * @param correct       whether the chosen answer was correct
     * @param chosenAnswer  the answer the player confirmed
     * @param correctAnswer the correct answer
     */
    public static void showResult(Window owner, boolean correct, String chosenAnswer,
                                  String correctAnswer) {
        Dialog<Void> dialog = create(owner, "Question result");

        Label verdict = Ui.label(correct ? "✔  Correct answer" : "✘  Wrong answer",
                correct ? "answer-correct" : "answer-wrong");
        Label chosen = Ui.label("Your answer: " + chosenAnswer, "body");
        chosen.setWrapText(true);
        chosen.setMinHeight(Region.USE_PREF_SIZE); // FR-UI-04: show the whole text, wrapped
        Label right = Ui.label("Correct answer: " + correctAnswer, "body");
        right.setWrapText(true);
        right.setMinHeight(Region.USE_PREF_SIZE); // FR-UI-04: show the whole text, wrapped
        Label hint = Ui.label("The piece's movement is shown in the game messages.", "muted");
        hint.setWrapText(true);
        hint.setMinHeight(Region.USE_PREF_SIZE); // FR-UI-04: show the whole text, wrapped
        VBox content = new VBox(10, verdict, chosen, right, hint);
        content.setPadding(new Insets(12));
        content.setPrefWidth(480);
        dialog.getDialogPane().setContent(content);

        ButtonType ok = new ButtonType("Continue", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().add(ok);
        dialog.getDialogPane().lookupButton(ok).getStyleClass().add("primary");
        dialog.showAndWait();
    }

    /**
     * Creates an owned dialog for a step in the question flow.
     *
     * @param owner window that owns the dialog
     * @param header dialog heading
     * @param <T> type of result returned by the dialog
     * @return modal dialog with the supplied heading
     */
    private static <T> Dialog<T> create(Window owner, String header) {
        Dialog<T> dialog = new Dialog<>();
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.setTitle("Question");
        dialog.setHeaderText(header);
        dialog.getDialogPane().getStylesheets().add(
                QuestionDialog.class.getResource("/styles/cobra.css").toExternalForm());
        // FR-UI-04: the dialog grows to its content, so long questions and answers wrap instead of being cut off.
        dialog.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        return dialog;
    }

    /**
     * Converts an internal name to a readable caption.
     *
     * @param level question difficulty
     * @return display label with initial capital
     */
    private static String title(Difficulty level) {
        String name = level.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }
}
