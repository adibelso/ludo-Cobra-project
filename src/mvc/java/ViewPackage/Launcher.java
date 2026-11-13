package ViewPackage;

/**
 * Plain main class for a runnable jar (DC-07). A class that does not extend
 * Application lets the JavaFX runtime start from the class path.
 */
public final class Launcher {
    private Launcher() { }

    public static void main(String[] args) {
        MainApp.main(args);
    }
}
