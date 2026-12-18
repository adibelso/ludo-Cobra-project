package ModelPackage;

/** Receives game events without coupling the model to a specific view. */
@FunctionalInterface
public interface GameListener {
    void onGameEvent(GameEvent event);
}