package Controller;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

import java.util.Objects;

/**
 * FR-BRD-05: the global game timer. Calls its callback once per second on the
 * JavaFX Application Thread while running. The elapsed time itself is kept in
 * the Model (Game.tick / Game.getElapsedTime), so game logic stays testable
 * without JavaFX.
 *
 * Other components only call start() and stop().
 */
public final class GameTimer {
    private final Timeline timeline;

    /**
     * Creates a clock driven by one-second JavaFX ticks.
     *
     * @param onSecond called every second while the timer runs
     */
    public GameTimer(Runnable onSecond) {
        Objects.requireNonNull(onSecond);
        timeline = new Timeline(new KeyFrame(Duration.seconds(1), event -> onSecond.run()));
        timeline.setCycleCount(Animation.INDEFINITE);
    }

    /** Starts counting; call when the board is displayed. */
    public void start() {
        timeline.play();
    }

    /** Stops counting; safe to call more than once. */
    public void stop() {
        timeline.stop();
    }

    /** {@return true while the clock is ticking} */
    public boolean isRunning() {
        return timeline.getStatus() == Animation.Status.RUNNING;
    }
}
