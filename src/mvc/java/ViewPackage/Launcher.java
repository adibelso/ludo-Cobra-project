package ViewPackage;

/**
 * Plain main class for a runnable jar (DC-07). A class that does not extend
 * Application lets the JavaFX runtime start from the class path.
 */
public final class Launcher {
    /** This utility exposes only static operations. */
    private Launcher() { }

    /**
     * Launches the JavaFX application with the supplied command-line options.
     *
     * @param args command-line arguments passed to JavaFX
     */
    public static void main(String[] args) {
        MainApp.main(args);
    }
}
