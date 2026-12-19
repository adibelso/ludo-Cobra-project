package Controller;

import ModelPackage.Game;
import ModelPackage.GameManager;
import ModelPackage.GameRecord;
import ModelPackage.GameSetting;
import ModelPackage.GameStatus;
import ModelPackage.Question;
import ModelPackage.SysData;
import ViewPackage.AdminLoginView;
import ViewPackage.Dialogs;
import ViewPackage.GameHistoryView;
import ViewPackage.GameSetupView;
import ViewPackage.GameView;
import ViewPackage.MainMenuView;
import ViewPackage.QuestionManagementView;
import ViewPackage.ResultsView;
import ViewPackage.RulesView;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;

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

    private final BooleanProperty diceSoundEnabled = new SimpleBooleanProperty(true);
    private GameController gameController;
    private GameTimer gameTimer;
    private QuestionManagementView questionManagement;

    /**
     * Creates the shared scene and routes native close requests through exit confirmation.
     *
     * @param stage primary application window
     * @param manager coordinator for the game session
     */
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
                this::showGameHistory,
                this::showAdminLogin,
                this::requestExit);
        show(menu.getRoot());
    }

    /** FR-UI-07 / FR-HIS-03: loads the completed games and opens the history table. */
    public void showGameHistory() {
        SysData data = SysData.getInstance();
        List<GameRecord> records;
        try {
            records = data.loadHistory();
        } catch (IllegalStateException exception) {
            // NFR-REL-01: the reason is shown and the application keeps running.
            Dialogs.notice(stage, "Game History", exception.getMessage());
            return;
        }
        show(new GameHistoryView(records, this::showMainMenu).getRoot());
        // NFR-REL-02 / FR-UI-13: damaged rows are skipped, and the user is told about them.
        int skipped = data.getSkippedHistoryRows();
        if (skipped > 0) {
            Dialogs.notice(stage, "Game History", skipped == 1
                    ? "1 saved game could not be read and is not shown."
                    : skipped + " saved games could not be read and are not shown.");
        }
    }

    /** FR-NAV-02: Question Management always opens the Administrator Login, never the wizard. */
    public void showAdminLogin() {
        AdminLoginView[] login = new AdminLoginView[1];
        login[0] = new AdminLoginView(this::showMainMenu, () -> attemptLogin(login[0]));
        show(login[0].getRoot());
    }

    /**
     * FR-ADM-02 / FR-UI-09: opens the wizard only after the password was verified.
     *
     * @param login form containing the entered password
     */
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
        showInstallationWarning();
        if (verified) {
            showQuestionManagement();
        } else {
            login.showError("Incorrect password. Please try again.");
        }
    }

    /** FR-UI-10: opens the wizard with the current bank after a successful login. */
    private void showQuestionManagement() {
        SysData data = SysData.getInstance();
        try {
            data.initializeQuestionBank();
        } catch (IllegalStateException exception) {
            data.logoutAdmin();
            Dialogs.notice(stage, "Question Management", exception.getMessage());
            showAdminLogin();
            return;
        }
        showInstallationWarning();
        questionManagement = new QuestionManagementView(stage, this::closeQuestionManagement,
                question -> saveQuestionChange(() -> data.addQuestion(question), "Question added."),
                question -> saveQuestionChange(() -> data.updateQuestion(question), "Question updated."),
                this::deleteQuestion);
        questionManagement.showQuestions(data.getQuestionsForAdmin(), "");
        show(questionManagement.getRoot());
    }

    /**
     * Applies a wizard action and returns errors for display by the editor.
     *
     * @param change operation that returns validation errors
     * @param message success notice after a saved change
     * @return validation errors, or an empty list after a successful save
     */
    private List<String> saveQuestionChange(Supplier<List<String>> change, String message) {
        try {
            List<String> errors = change.get();
            if (errors.isEmpty()) {
                questionManagement.showQuestions(SysData.getInstance().getQuestionsForAdmin(), message);
            }
            return errors;
        } catch (IllegalStateException exception) {
            return List.of(exception.getMessage());
        }
    }

    /**
     * Requests confirmation before removing the selected question.
     *
     * @param question question to validate or persist
     */
    private void deleteQuestion(Question question) {
        if (!Dialogs.confirm(stage, "Delete Question", "Delete question " + question.getId() + "?",
                "Delete", "Cancel")) {
            return;
        }
        List<String> errors = saveQuestionChange(
                () -> SysData.getInstance().deleteQuestion(question.getId()), "Question deleted.");
        if (!errors.isEmpty()) {
            Dialogs.notice(stage, "Question could not be deleted", String.join("\n", errors));
        }
    }

    /** FR-ADM-04: closing the wizard ends the administrator session; re-entry needs the password. */
    private void closeQuestionManagement() {
        endQuestionManagementSession();
        showMainMenu();
    }

    /** Clears the administrator session and discards the editor when leaving management. */
    private void endQuestionManagementSession() {
        if (questionManagement != null) {
            SysData.getInstance().logoutAdmin();
            questionManagement = null;
        }
    }

    /**
     * FR-SI-03: waits for startup loading before accepting player input. A missing, damaged or invalid bank
     * is reported and the application keeps running (NFR-REL-01); the Easy board needs no questions.
     * Call after the stage is shown so the notice has an owner window.
     *
     * @param loading background operation that installs and reads the local question bank
     */
    public void finishQuestionBankLoad(CompletableFuture<Void> loading) {
        SysData data = SysData.getInstance();
        try {
            loading.join();
        } catch (CompletionException failure) {
            if (!(failure.getCause() instanceof IllegalStateException exception)) {
                throw failure;
            }
            Dialogs.notice(stage, "Question bank not loaded",
                    exception.getMessage() + "\n\nQuestion squares will be skipped until the bank is fixed.");
            return;
        }
        showInstallationWarning();
        List<String> problems = data.validateQuestionBank();
        if (!problems.isEmpty()) {
            Dialogs.notice(stage, "Question bank has problems",
                    String.join("\n", problems.subList(0, Math.min(5, problems.size())))
                            + (problems.size() > 5 ? "\n… and " + (problems.size() - 5) + " more." : ""));
        }
    }

    /** Report a failed first-run copy even when the bundled data can still be used. */
    private void showInstallationWarning() {
        String warning = SysData.getInstance().pollInstallationWarning();
        if (warning != null) {
            Dialogs.notice(stage, "Local data", warning);
        }
    }

    /** Opens a new setup form wired to the start and return actions. */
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
        endQuestionManagementSession();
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

    /**
     * Starts play from setup and connects the board to its game controller.
     *
     * @param setup form containing player and difficulty selections
     */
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

        GameView view = new GameView(diceSoundEnabled, setup);
        GameController controller = new GameController(manager, view,
                () -> RulesView.show(stage), this::requestLeaveGame, this::showResults);
        // FR-SET-02: Easy, Medium and Hard can all be started.
        try {
            controller.startGame(settings);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            view.stopDiceEffects();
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

    /**
     * Called by GameController once the game is finished (FR-END-03 / FR-END-04): stops the timer,
     * disables gameplay, saves the game to history and then shows the results. If saving fails,
     * the results still appear, followed by an error message.
     *
     * @param game game whose current state is being processed
     */
    private void showResults(Game game) {
        stopTimer();
        if (gameController != null) {
            gameController.deactivate();
            gameController = null;
        }
        String saveError = null;
        try {
            manager.finishGame();
        } catch (IllegalStateException | IllegalArgumentException exception) {
            saveError = exception.getMessage();
        }
        ResultsView results = new ResultsView(
                this::showGameSetup, this::showMainMenu, this::showGameHistory);
        results.showResults(game, game.getElapsedTime());
        show(results.getRoot());
        if (saveError != null) {
            // saveError already says "The game could not be saved to history: <reason>".
            Dialogs.notice(stage, "Game not saved", saveError + "\nThe results are still shown.");
        }
    }

    /** {@return true while the current game is active} */
    private boolean isGameInProgress() {
        return gameController != null
                && gameController.getGame() != null
                && gameController.getGame().getStatus() == GameStatus.ACTIVE;
    }

    /** Stops play and discards the unfinished game without saving a result. */
    private void abandonGame() {
        stopTimer();
        if (gameController != null) {
            gameController.deactivate();
            gameController = null;
        }
        manager.abandonGame();
    }

    /** Stops the active game clock before leaving the board. */
    private void stopTimer() {
        if (gameTimer != null) {
            gameTimer.stop();
            gameTimer = null;
        }
    }

    /**
     * Replaces the screen while keeping the window and stylesheet.
     *
     * @param root screen to display
     */
    private void show(Parent root) {
        scene.setRoot(root);
    }

    /**
     * Row messages for the setup form; mirrors the rules in GameSetting.validate().
     *
     * @param setup form containing player and difficulty selections
     * @return errors indexed by zero-based player row
     */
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
