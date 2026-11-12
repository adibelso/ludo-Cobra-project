package View;

import Controller.AppNavigator;
import Model.GameManager;
import javafx.application.Application;
import javafx.scene.text.Font;
import javafx.stage.Stage;

/** FR-NAV-01: JavaFX entry point; opens the Main Menu on launch. */
public final class MainApp extends Application {

    @Override
    public void start(Stage stage) {
        Font.loadFont(MainApp.class.getResourceAsStream("/fonts/Fredoka.ttf"), 15);
        stage.setTitle("COBRA Ludo");
        stage.setMinWidth(640);
        stage.setMinHeight(520);
        new AppNavigator(stage, new GameManager()).showMainMenu();
        stage.show();
    }

    /** Use Launcher.main from a packaged jar; this works from the IDE and javafx:run. */
    public static void main(String[] args) {
        launch(MainApp.class, args);
    }
}
