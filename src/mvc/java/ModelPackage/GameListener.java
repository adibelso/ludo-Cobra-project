package ModelPackage;

/** Receives game events without coupling the model to a specific view. */
@FunctionalInterface
public interface GameListener {
    /**
     * Receives a model change published by the game manager.
     *
     * @param event change published by the game manager
     */
    void onGameEvent(GameEvent event);
}