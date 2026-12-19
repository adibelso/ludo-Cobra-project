package ViewPackage;

import ModelPackage.Difficulty;
import ModelPackage.Question;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** Displays the question bank and collects administrator edits for the controller (FR-UI-10). */
public final class QuestionManagementView {
    private final TableView<Question> table = new TableView<>();
    private final Label status = Ui.label("", "muted");
    private final VBox root;

    /**
     * Creates the wizard. Write callbacks return validation messages or an empty list on success.
     *
     * @param owner window that owns the dialog
     * @param onBack returns to the main menu
     * @param onAdd saves a new question and returns any errors
     * @param onUpdate saves changes to a question and returns any errors
     * @param onDelete requests deletion of the selected question
     */
    public QuestionManagementView(Window owner, Runnable onBack,
                                  Function<Question, List<String>> onAdd,
                                  Function<Question, List<String>> onUpdate,
                                  Consumer<Question> onDelete) {
        addColumn("ID", 58, question -> Integer.toString(question.getId()));
        addColumn("Question", 300, Question::getText);
        addColumn("Level", 90, question -> question.getLevel().name());
        for (int index = 0; index < Question.ANSWER_COUNT; index++) {
            int answerIndex = index;
            addColumn("Answer " + (index + 1), 145, question ->
                    question.getAnswers().size() > answerIndex ? question.getAnswers().get(answerIndex) : "");
        }
        addColumn("Correct", 75, question -> Integer.toString(question.getCorrectAnswerIndex() + 1));
        table.setPlaceholder(Ui.label("No questions to display.", "muted"));
        VBox.setVgrow(table, Priority.ALWAYS);

        Button add = Ui.button("Add", "primary", () -> showEditor(owner, null, onAdd));
        Button edit = Ui.button("Edit", "secondary",
                () -> showEditor(owner, table.getSelectionModel().getSelectedItem(), onUpdate));
        Button delete = Ui.button("Delete", "secondary",
                () -> onDelete.accept(table.getSelectionModel().getSelectedItem()));
        edit.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        delete.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());

        HBox actions = new HBox(10, Ui.button("Back to Menu", "secondary", onBack), add, edit, delete);
        root = new VBox(14, Ui.label("Question Management", "h1"), actions, table, status);
        root.setPadding(new Insets(24));
    }

    /**
     * Returns the screen root for the navigator.
     *
     * @return root node of this screen
     */
    public Parent getRoot() {
        return root;
    }

    /**
     * Displays the latest bank and the result of the last successful operation.
     *
     * @param questions current questions to display
     * @param message text shown to the user
     */
    public void showQuestions(List<Question> questions, String message) {
        table.getItems().setAll(questions);
        status.setText(message);
    }

    /**
     * Adds a question table column using the provided value extractor.
     *
     * @param title heading shown to the user
     * @param width width in pixels
     * @param value extractor for the displayed question field
     */
    private void addColumn(String title, double width, Function<Question, String> value) {
        TableColumn<Question, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        column.setCellFactory(ignored -> new TableCell<>() {
            private final Label content = Ui.label("", "body");

            {
                content.maxWidthProperty().bind(widthProperty().subtract(16));
            }

            /**
             * Refreshes a reused cell and clears content when the row is empty.
             *
             * @param text value displayed in the table cell
             * @param empty whether this table cell has no row
             */
            @Override
            protected void updateItem(String text, boolean empty) {
                super.updateItem(text, empty);
                content.setText(text);
                setGraphic(empty ? null : content);
            }
        });
        table.getColumns().add(column);
    }

    /**
     * Edits an existing question or creates a new one and displays errors returned by onSave.
     *
     * @param owner window that owns the dialog
     * @param existing question to edit, or null when adding
     * @param onSave validates and persists the edited question
     */
    private void showEditor(Window owner, Question existing, Function<Question, List<String>> onSave) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle(existing == null ? "Add Question" : "Edit Question");
        dialog.getDialogPane().getStylesheets().add(
                QuestionManagementView.class.getResource("/styles/cobra.css").toExternalForm());

        TextField id = new TextField();
        id.setAccessibleText("Question ID");
        TextArea text = new TextArea();
        text.setAccessibleText("Question text");
        text.setWrapText(true);
        text.setPrefRowCount(2);
        ComboBox<Difficulty> level = new ComboBox<>();
        level.setAccessibleText("Difficulty");
        level.getItems().setAll(Difficulty.values());
        ComboBox<Integer> correct = new ComboBox<>();
        correct.setAccessibleText("Correct answer");
        List<TextField> answers = new ArrayList<>();
        VBox fields = new VBox(6, Ui.label("ID", "field-label"), id,
                Ui.label("Question", "field-label"), text, Ui.label("Level", "field-label"), level);
        for (int index = 0; index < Question.ANSWER_COUNT; index++) {
            String label = "Answer " + (index + 1);
            TextField answer = new TextField();
            answer.setAccessibleText(label);
            answers.add(answer);
            correct.getItems().add(index + 1);
            fields.getChildren().addAll(Ui.label(label, "field-label"), answer);
        }

        Label errors = Ui.label("", "error-summary");
        errors.visibleProperty().bind(errors.textProperty().isNotEmpty());
        errors.managedProperty().bind(errors.visibleProperty());
        fields.getChildren().addAll(Ui.label("Correct answer", "field-label"), correct, errors);
        if (existing != null) {
            id.setText(Integer.toString(existing.getId()));
            id.setEditable(false);
            text.setText(existing.getText());
            level.setValue(existing.getLevel());
            for (int index = 0; index < Math.min(answers.size(), existing.getAnswers().size()); index++) {
                answers.get(index).setText(existing.getAnswers().get(index));
            }
            int selected = existing.getCorrectAnswerIndex() + 1;
            if (correct.getItems().contains(selected)) {
                correct.setValue(selected);
            }
        }

        var scroll = Ui.scroll(fields);
        scroll.setPrefViewportWidth(440);
        scroll.setPrefViewportHeight(Math.min(480, Math.max(240, owner.getHeight() - 150)));
        dialog.getDialogPane().setContent(scroll);
        ButtonType save = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(save,
                new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE));
        dialog.getDialogPane().lookupButton(save).addEventFilter(ActionEvent.ACTION, event -> {
            int questionId;
            try {
                questionId = Integer.parseInt(id.getText().strip());
            } catch (NumberFormatException exception) {
                errors.setText("Enter a positive whole number for the ID.");
                scroll.setVvalue(1);
                event.consume();
                return;
            }
            Question question = new Question(questionId, text.getText().strip(), level.getValue(),
                    answers.stream().map(answer -> answer.getText().strip()).toList(),
                    correct.getValue() == null ? -1 : correct.getValue() - 1);
            List<String> problems = onSave.apply(question);
            if (!problems.isEmpty()) {
                errors.setText(String.join("\n", problems));
                scroll.setVvalue(1);
                event.consume();
            }
        });
        dialog.showAndWait();
    }
}
