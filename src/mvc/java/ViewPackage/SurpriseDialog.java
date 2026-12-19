package ViewPackage;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import ModelPackage.Piece;
import ModelPackage.Player;
import ModelPackage.SurpriseType;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

/**
 * Displays the effects of landing on a surprise square.
 */
public final class SurpriseDialog {

    /** Prevents instantiation of this utility class. */
    private SurpriseDialog() {
    }

    /**
     * Shows an explanation of the surprise effect.
     *
     * @param owner the game window that owns the dialog
     * @param surprise the surprise drawn by the model
     */
    public static void showEffect(Window owner, SurpriseType surprise) {
        Dialogs.notice(owner, "Surprise!", effectMessage(surprise));
    }

    /**
     * A setback can trigger an effect on another player's piece (FR-UI-05).
     *
     * @param surprise effect being announced
     * @return explanation of the resolved surprise
     */
    static String effectMessage(SurpriseType surprise) {
        return switch (surprise) {
            case DIRECT_HOME -> "The piece goes straight home.";
            case OPPONENT_BACK -> "No opponent piece can move back. The surprise was cancelled.";
            case RETURN_CASTLE -> "The piece returns to the castle.";
            case BACK_THREE -> "The piece attempts to move back three squares.";
            case LOSE_NEXT_TURN -> "You lose your next turn.";
            case EXTRA_ROLL -> "You get an extra roll with the Steps and UltraBoost dice.";
        };
    }

    /**
     * Lets the player choose an opponent and one of that opponent's eligible pieces.
     *
     * @param owner the game window that owns the dialog
     * @param opponents the opponents available for selection
     * @param eligiblePieces the pieces the model allows the player to choose
     * @param onTargetStep receives true when a piece can be selected for the opponent
     * @return the confirmed piece, or an empty result if no piece is eligible
     */
    public static Optional<Piece> chooseTarget(
            Window owner, List<Player> opponents, List<Piece> eligiblePieces,
            Consumer<Boolean> onTargetStep) {
        if (eligiblePieces.isEmpty()) {
            return Optional.empty();
        }

        Dialog<Piece> dialog = new Dialog<>();
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.setTitle("Surprise!");
        dialog.setHeaderText("Move an opponent's piece back");

        ComboBox<String> opponentBox = new ComboBox<>();
        opponentBox.setPromptText("Choose an opponent");
        for (Player opponent : opponents) {
            opponentBox.getItems().add(opponent.getName() + " (" + opponent.getColor() + ")");
        }

        ComboBox<String> pieceBox = new ComboBox<>();
        pieceBox.setPromptText("Choose a piece");
        pieceBox.setDisable(true);

        Label status = new Label("Choose an opponent to see their eligible pieces.");
        status.setWrapText(true);
        opponentBox.getSelectionModel().selectedIndexProperty().addListener(
                (observable, oldIndex, newIndex) -> {
                    Player opponent = opponents.get(newIndex.intValue());
                    pieceBox.getSelectionModel().clearSelection();
                    pieceBox.getItems().clear();

                    List<Piece> pieces = opponent.getPieces();
                    for (int index = 0; index < pieces.size(); index++) {
                        Piece piece = pieces.get(index);
                        if (eligiblePieces.contains(piece)) {
                            pieceBox.getItems().add("Piece " + (index + 1));
                        }
                    }

                    boolean hasEligiblePieces = !pieceBox.getItems().isEmpty();
                    pieceBox.setDisable(!hasEligiblePieces);
                    onTargetStep.accept(hasEligiblePieces);
                    status.setText(hasEligiblePieces
                            ? "Choose a piece to move back."
                            : "No eligible pieces. Choose another opponent.");
                });

        VBox content = new VBox(10, opponentBox, pieceBox, status);
        content.setPadding(new Insets(12));
        content.setPrefWidth(390);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getStylesheets().add(
                SurpriseDialog.class.getResource("/styles/cobra.css").toExternalForm());

        ButtonType confirm = new ButtonType("Confirm", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().add(confirm);
        dialog.getDialogPane().lookupButton(confirm).disableProperty().bind(
                pieceBox.getSelectionModel().selectedIndexProperty().lessThan(0));

        dialog.setResultConverter(button -> {
            if (button != confirm || pieceBox.getSelectionModel().isEmpty()) {
                return null;
            }
            Player opponent = opponents.get(opponentBox.getSelectionModel().getSelectedIndex());
            List<Piece> choices = opponent.getPieces().stream()
                    .filter(eligiblePieces::contains)
                    .toList();
            return choices.get(pieceBox.getSelectionModel().getSelectedIndex());
        });
        // FR-SUR-02: a native close can hide the stage even if the Dialog event
        // is consumed, leaving the game waiting for a target with no controls.
        dialog.setOnShown(event -> dialog.getDialogPane().getScene().getWindow()
                .addEventFilter(WindowEvent.WINDOW_CLOSE_REQUEST, request -> request.consume()));
        dialog.setOnCloseRequest(event -> {
            if (dialog.getResult() == null) {
                event.consume();
            }
        });

        return dialog.showAndWait();
}   
}