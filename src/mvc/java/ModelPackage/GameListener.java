package ModelPackage;

@FunctionalInterface
public interface GameListener {
    void onGameEvent(GameEvent event);
}