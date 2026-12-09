package Controller;

import ModelPackage.Game;
import ModelPackage.GameManager;
import ModelPackage.GameSetting;
import ModelPackage.GameStatus;
import ModelPackage.SysData;
import ViewPackage.AdminLoginView;
import ViewPackage.Dialogs;
import ViewPackage.GameSetupView;
import ViewPackage.GameView;
import ViewPackage.MainMenuView;
import ViewPackage.ResultsView;
import ViewPackage.RulesView;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Moves between screens and owns the confirmations around leaving.
 * SRS: FR-NAV-02 (administrator login before question management), FR-NAV-03 (Back to Menu),
 * FR-NAV-04 (leave game confirmation, no history for unfinished games), FR-NAV-05 (Exit
 * confirmation), FR-BRD-05 (timer lifecycle).
 *
 * All methods run on the JavaFX Application Thread.
 */
public final class AppNavigator {
    private final Stage stage;
    private final Scene scene;
    private final GameManager manager;

    private GameController gameController;
    private GameTimer gameTimer;

    public AppNavigator(Stage stage, GameManager manager) {
        this.stage = Objects.requireNonNull(stage);
        this.manager = Objects.requireNonNull(manager);
        scene = new Scene(new StackPane(), 1200, 800);
        scene.getStylesheets().add(
                AppNavigator.class.getResource("/styles/cobra.css").toExternalForm());
        stage.setScene(scene);
        // FR-NAV-05: closing the window is treated like the Exit button.
        stage.setOnCloseRequest(event -> {
            event.consume();
            requestExit();
        });
    }

    /** FR-NAV-01 / FR-NAV-03: the Main Menu, the target of every Back to Menu option. */
    public void showMainMenu() {
        MainMenuView menu = new MainMenuView(
                this::showGameSetup,
                () -> RulesView.show(stage),
                () -> Dialogs.notice(stage, "Game History",
                        "Game history will be available in a later version."),
                this::showAdminLogin,
                this::requestExit);
        show(menu.getRoot());
    }

    /** FR-NAV-02: Question Management always opens the Administrator Login, never the wizard. */
    public void showAdminLogin() {
        AdminLoginView[] login = new AdminLoginView[1];
        login[0] = new AdminLoginView(this::showMainMenu, () -> attemptLogin(login[0]));
        show(login[0].getRoot());
    }

    /** FR-ADM-02 / FR-UI-09: opens the wizard only after the password was verified. */
    private void attemptLogin(AdminLoginView login) {
        String password = login.getPassword();
        if (password.isEmpty()) {
            login.showError("Enter the administrator password.");
            return;
        }
        boolean verified;
        try {
            verified = SysData.getInstance().loginAdmin(password);
        } catch (IllegalStateException exception) {
            // NFR-REL-01: a missing or damaged admin.dat is reported; the application keeps running.
            login.showError(exception.getMessage());
            return;
        }
        if (verified) {
            showQuestionManagement();
        } else {
            login.showError("Incorrect password. Please try again.");
        }
    }

    /**
     * FR-UI-10: the Question Management Wizard (Adi, iteration 3). Until it is merged, this only
     * confirms the login. FR-ADM-04: the session ends when the wizard closes.
     */
    private void showQuestionManagement() {
        Dialogs.notice(stage, "Question Management",
                "Logged in as administrator. The Question Management Wizard will open here.");
        closeQuestionManagement();
    }

    /** FR-ADM-04: closing the wizard ends the administrator session; re-entry needs the password. */
    private void closeQuestionManagement() {
        SysData.getInstance().logoutAdmin();
        showMainMenu();
    }

    /**
     * FR-SI-03: loads the encrypted question bank at startup. A missing, damaged or invalid bank
     * is reported and the application keeps running (NFR-REL-01); the Easy board needs no questions.
     * Call after the stage is shown so the notice has an owner window.
     */
    public void loadQuestionBank() {
        SysData data = SysData.getInstance();
        try {
            data.loadQuestions();
        } catch (IllegalStateException exception) {
            Dialogs.notice(stage, "Question bank not loaded",
                    exception.getMessage() + "\n\nQuestion squares will be skipped until the bank is fixed.");
            return;
        }
        List<String> problems = data.validateQuestionBank();
        if (!problems.isEmpty()) {
            Dialogs.notice(stage, "Question bank has problems",
                    String.join("\n", problems.subList(0, Math.min(5, problems.size())))
                            + (problems.size() > 5 ? "\n… and " + (problems.size() - 5) + " more." : ""));
        }
    }

    public void showGameSetup() {
        GameSetupView[] setup = new GameSetupView[1];
        setup[0] = new GameSetupView(this::showMainMenu, () -> startGame(setup[0]));
        show(setup[0].getRoot());
    }

    /** FR-NAV-05: asks before closing; warns that an unfinished game is not saved. */
    public void requestExit() {
        boolean inGame = isGameInProgress();
        String message = inGame
                ? "The current game is not finished and will not be saved to history. Exit COBRA Ludo?"
                : "Are you sure you want to exit COBRA Ludo?";
        if (!Dialogs.confirm(stage, "Exit", message, "Exit", "Cancel")) {
            return;
        }
        if (inGame) {
            abandonGame();
        }
        // History is saved synchronously when a game ends (FR-END-03), so no
        // file write can still be in progress when this handler runs.
        // Hide first and exit on the next pulse: exiting while the confirmation
        // dialog is still closing crashes the JavaFX native layer on macOS.
        stage.hide();
        Platform.runLater(Platform::exit);
    }

    /** FR-NAV-04: leaving needs confirmation, and the unfinished game is discarded. */
    private void requestLeaveGame() {
        if (!isGameInProgress()) {
            showMainMenu();
            return;
        }
        boolean leave = Dialogs.confirm(stage, "Leave game",
                "The game is not finished. If you leave now, it will not be saved to history.",
                "Leave game", "Keep playing");
        if (leave) {
            abandonGame();
            showMainMenu();
        }
    }

    private void startGame(GameSetupView setup) {
        Map<Integer, String> errors = nameErrors(setup);
        GameSetting settings = new GameSetting(
                setup.getSelectedDifficulty(), setup.getPlayerNamesByColor());
        if (!errors.isEmpty() || !settings.validate()) {
            if (errors.isEmpty()) {
                errors.put(0, "Check the player names and colors.");
            }
            setup.showErrors(errors);
            return;
        }

        GameView view = new GameView();
        GameController controller = new GameController(manager, view,
                () -> RulesView.show(stage), this::requestLeaveGame, this::showResults);
        // FR-SET-02: Easy, Medium and Hard can all be started.
        try {
            controller.startGame(settings);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            Dialogs.notice(stage, "Game not started",
                    "The game could not be started. Please check the settings and try again.");
            return;
        }

        gameController = controller;
        Game game = controller.getGame();
        show(view.getRoot());
        // FR-BRD-05: the timer starts when the board is displayed.
        gameTimer = new GameTimer(() -> {
            game.tick();
            controller.updateElapsedTime(game.getElapsedTime());
        });
        gameTimer.start();
    }

    /** Called by GameController once the game is finished (FR-END-03 / FR-END-04). */
    private void showResults(Game game) {
        stopTimer();
        if (gameController != null) {
            gameController.deactivate();
            gameController = null;
        }
        ResultsView results = new ResultsView(this::showGameSetup, this::showMainMenu);
        results.showResults(game, game.getElapsedTime());
        show(results.getRoot());
    }

    private boolean isGameInProgress() {
        return gameController != null
                && gameController.getGame() != null
                && gameController.getGame().getStatus() == GameStatus.ACTIVE;
    }

    private void abandonGame() {
        stopTimer();
        if (gameController != null) {
            gameController.deactivate();
            gameController = null;
        }
        manager.abandonGame();
    }

    private void stopTimer() {
        if (gameTimer != null) {
            gameTimer.stop();
            gameTimer = null;
        }
    }

    private void show(Parent root) {
        scene.setRoot(root);
    }

    /** Row messages for the setup form; mirrors the rules in GameSetting.validate(). */
    private static Map<Integer, String> nameErrors(GameSetupView setup) {
        List<String> names = new ArrayList<>(setup.getPlayerNamesByColor().values());
        Map<Integer, String> errors = new HashMap<>();
        Map<String, Integer> firstUse = new LinkedHashMap<>();
        for (int index = 0; index < names.size(); index++) {
            String name = names.get(index) == null ? "" : names.get(index).strip();
            if (name.isEmpty()) {
                errors.put(index, "Enter a name of 1–15 characters.");
                continue;
            }
            String key = name.toLowerCase(Locale.ROOT);
            if (firstUse.containsKey(key)) {
                errors.put(index, "This name is already used by Player " + (firstUse.get(key) + 1) + ".");
            } else {
                firstUse.put(key, index);
            }
        }
        return errors;
    }
}
