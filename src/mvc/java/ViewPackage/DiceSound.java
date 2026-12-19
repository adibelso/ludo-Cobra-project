package ViewPackage;

import java.io.IOException;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/** Owns a single game screen's clip. Only the audio worker touches the mixer. */
final class DiceSound implements AutoCloseable {
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "cobra-dice-audio");
        thread.setDaemon(true);
        return thread;
    });
    private Clip clip;
    private boolean prepared;
    private volatile int generation;

    /** Preload the bundled recording without delaying the first JavaFX pulse. */
    void prepare() {
        if (prepared || worker.isShutdown()) return;
        prepared = true;
        worker.execute(() -> {
            URL sound = DiceSound.class.getResource("/audio/dice-roll.wav");
            if (sound == null) return;
            try (var stream = AudioSystem.getAudioInputStream(sound)) {
                clip = AudioSystem.getClip();
                clip.open(stream);
            } catch (IOException | UnsupportedAudioFileException | LineUnavailableException
                     | IllegalArgumentException | SecurityException unavailable) {
                // A missing mixer or unsupported format must not prevent a roll.
                release();
            }
        });
    }

    /** Restart one clip per roll. Skip stale requests if the mixer was slow to open. */
    void play() {
        int request = ++generation;
        long start = System.nanoTime();
        worker.execute(() -> {
            if (clip == null || request != generation) return;
            silence();
            long elapsed = (System.nanoTime() - start) / 1000;
            if (elapsed >= clip.getMicrosecondLength()) return;
            clip.setMicrosecondPosition(elapsed);
            if (request == generation) clip.start();
        });
    }

    /** Mute immediately and invalidate any playback still waiting for the mixer. */
    void stop() {
        generation++;
        worker.execute(this::silence);
    }

    /** Stops playback of the current dice effect. */
    private void silence() {
        if (clip != null && clip.isOpen()) {
            clip.stop();
            clip.flush();
        }
    }

    /** Releases the audio clip held by this screen. */
    private void release() {
        if (clip != null) {
            silence();
            clip.close();
            clip = null;
        }
    }

    /** Discard queued rolls and close the line after any in-flight mixer operation. */
    @Override
    public void close() {
        if (worker.isShutdown()) return;
        generation++;
        worker.execute(this::release);
        worker.shutdown();
    }
}
