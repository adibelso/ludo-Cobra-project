package ViewPackage;

import Controller.AppNavigator;
import ModelPackage.GameManager;
import ModelPackage.SysData;
import javafx.application.Application;
import javafx.geometry.Rectangle2D;
import javafx.scene.text.Font;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.util.concurrent.CompletableFuture;

/** FR-NAV-01: JavaFX entry point; opens the Main Menu on launch. */
public final class MainApp extends Application {

    /**
     * Prepares the main menu and checks the question bank before accepting input.
     *
     * @param stage primary application window
     */
    @Override
    public void start(Stage stage) {
        // Only disk access and model decoding overlap JavaFX setup. The menu cannot
        // accept input until the load is checked on the application thread below.
        CompletableFuture<Void> loading = CompletableFuture.runAsync(
                SysData.getInstance()::initializeQuestionBank);
        Font.loadFont(MainApp.class.getResourceAsStream("/fonts/Fredoka.ttf"), 15);
        stage.setTitle("COBRA Ludo");
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        stage.setMinWidth(Math.min(640, screen.getWidth()));
        stage.setMinHeight(Math.min(520, screen.getHeight()));
        AppNavigator navigator = new AppNavigator(stage, new GameManager());
        navigator.showMainMenu();
        stage.show();
        fitToScreen(stage, screen);
        navigator.finishQuestionBankLoad(loading);
    }

    /**
     * FR-UI-11: keeps the whole window, title bar included, inside the usable screen area.
     * On Windows with display scaling (e.g. 150% on a 1080p laptop) the default size is
     * taller than the screen, which hid the title bar and the bottom of every screen.
     *
     * @param stage primary application window
     * @param screen usable bounds of the primary display
     */
    private static void fitToScreen(Stage stage, Rectangle2D screen) {
        if (stage.getWidth() > screen.getWidth()) {
            stage.setWidth(screen.getWidth());
        }
        if (stage.getHeight() > screen.getHeight()) {
            stage.setHeight(screen.getHeight());
        }
        stage.setX(screen.getMinX() + (screen.getWidth() - stage.getWidth()) / 2);
        stage.setY(screen.getMinY() + (screen.getHeight() - stage.getHeight()) / 2);
    }

    /**
     * Starts JavaFX from the launcher or an IDE.
     *
     * @param args command-line arguments passed to JavaFX
     */
    public static void main(String[] args) {
        launch(MainApp.class, args);
    }
}
