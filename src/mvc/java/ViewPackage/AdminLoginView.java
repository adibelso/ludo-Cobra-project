package ViewPackage;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * FR-UI-09 / FR-ADM-02: the Administrator Login screen with a masked password field and an
 * error after a failed attempt. Presentation only; the Controller checks the password through
 * SysData and decides what happens next.
 *
 * <p>Owner: Roni &middot; first needed in iteration 3.</p>
 */
public final class AdminLoginView {
    private final StackPane root;
    private final PasswordField password = new PasswordField();
    private final Label error = Ui.label("", "error-summary");

    /**
     * Builds the password form and connects its navigation actions.
     *
     * @param onBack  FR-NAV-03: returns to the Main Menu
     * @param onLogin called when the user presses Log in or Enter in the password field
     */
    public AdminLoginView(Runnable onBack, Runnable onLogin) {
        password.setPromptText("Administrator password");
        password.setAccessibleText("Administrator password");
        password.setMaxWidth(Double.MAX_VALUE);
        password.setOnAction(event -> onLogin.run());
        password.textProperty().addListener((observable, oldText, text) -> hideError());

        error.setManaged(false);
        error.setVisible(false);

        Button login = Ui.button("Log in", "primary", onLogin);
        HBox actions = new HBox(10, Ui.button("Back to Menu", "secondary", onBack), login);
        actions.setAlignment(Pos.CENTER_RIGHT);

        VBox form = Ui.card(
                Ui.label("Password", "field-label"), password, error, actions);

        VBox page = new VBox(16,
                Ui.label("ADMINISTRATOR", "eyebrow"),
                Ui.label("Question Management", "h1"),
                Ui.label("Only the administrator can view and change the question bank. "
                        + "Enter the administrator password to continue.", "muted"),
                form);
        page.setMaxWidth(480);
        page.getStyleClass().add("setup-wrap");
        root = new StackPane(page);
        root.setAlignment(Pos.TOP_CENTER);
        Platform.runLater(password::requestFocus);
    }

    /** {@return root node of this screen} */
    public Parent getRoot() {
        return root;
    }

    /** {@return the entered password; read it once and do not keep it} */
    public String getPassword() {
        return password.getText();
    }

    /**
     * Shows an error under the password field, clears the field and puts the cursor back in it.
     *
     * @param message the error in plain English (FR-UI-13)
     */
    public void showError(String message) {
        password.clear();
        error.setText(message);
        error.setManaged(true);
        error.setVisible(true);
        password.requestFocus();
    }

    /** Clears the previous login warning. */
    private void hideError() {
        if (error.isVisible() && !password.getText().isEmpty()) {
            error.setManaged(false);
            error.setVisible(false);
        }
    }
}
