package ViewPackage;

import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

import java.util.Optional;

/**
 * FR-NAV-04 / FR-NAV-05 / FR-UI-13: confirmation and notice dialogs in plain English.
 * Presentation only; the caller decides what a confirmed choice does.
 */
public final class Dialogs {
    /** This utility exposes only static operations. */
    private Dialogs() { }

    /**
     * Asks the user to confirm an action. Cancel is the default button, so pressing
     * Enter by accident never confirms.
     *
     * @param owner window that owns the dialog
     * @param title heading shown to the user
     * @param message text shown to the user
     * @param confirmLabel caption for accepting the action
     * @param cancelLabel caption for dismissing the action
     * @return true only if the user pressed the confirm button
     */
    public static boolean confirm(Window owner, String title, String message,
                                  String confirmLabel, String cancelLabel) {
        ButtonType confirm = new ButtonType(confirmLabel, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType(cancelLabel, ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = create(Alert.AlertType.CONFIRMATION, owner, title, message);
        alert.getButtonTypes().setAll(confirm, cancel);
        alert.getDialogPane().lookupButton(confirm).getStyleClass().add("primary");
        ((Button) alert.getDialogPane().lookupButton(confirm)).setDefaultButton(false);
        ((Button) alert.getDialogPane().lookupButton(cancel)).setDefaultButton(true);
        Optional<ButtonType> choice = alert.showAndWait();
        return choice.isPresent() && choice.get() == confirm;
    }

    /**
     * Shows an information message with a single OK button.
     *
     * @param owner window that owns the dialog
     * @param title heading shown to the user
     * @param message text shown to the user
     */
    public static void notice(Window owner, String title, String message) {
        Alert notice = create(Alert.AlertType.INFORMATION, owner, title, message);
        notice.getButtonTypes().setAll(new ButtonType("OK", ButtonBar.ButtonData.OK_DONE));
        notice.showAndWait();
    }

    /**
     * Sets up a modal alert with the application stylesheet.
     *
     * @param type alert category
     * @param owner window that owns the dialog
     * @param title heading shown to the user
     * @param message text shown to the user
     * @return styled alert ready to display
     */
    private static Alert create(Alert.AlertType type, Window owner, String title, String message) {
        Alert alert = new Alert(type);
        if (owner != null) alert.initOwner(owner);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.getDialogPane().getStylesheets().add(
                Dialogs.class.getResource("/styles/cobra.css").toExternalForm());
        return alert;
    }
}
