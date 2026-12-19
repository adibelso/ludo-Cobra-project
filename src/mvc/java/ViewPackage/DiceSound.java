package ViewPackage;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.UnsupportedAudioFileException;

/** One output line per game. The FX thread signals changes, only the worker touches audio. */
final class DiceSound implements AutoCloseable {
    /** Device lookup, replaceable for tests without an audio device. */
    interface Output {
        /**
         * Obtain a line for the bundled recording.
         * @param format decoded PCM format
         * @return an unopened output line
         * @throws LineUnavailableException if the device is busy
         */
        SourceDataLine line(AudioFormat format) throws LineUnavailableException;
    }

    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "cobra-dice-audio");
        thread.setDaemon(true);
        return thread;
    });
    private final Output output;
    private SourceDataLine line;
    private byte[] samples;
    private int chunk;
    private boolean prepared;
    private volatile int generation;

    /** Use the system mixer. */
    DiceSound() {
        this(AudioSystem::getSourceDataLine);
    }

    /**
     * Select the audio output.
     * @param output provider used on the worker thread
     */
    DiceSound(Output output) {
        this.output = output;
    }

    /** Start opening the mixer during setup without delaying navigation. */
    void prepare() {
        if (prepared || worker.isShutdown()) return;
        prepared = true;
        worker.execute(() -> {
            try {
                var sound = DiceSound.class.getResource("/audio/dice-roll.wav");
                if (sound == null) return;
                try (var stream = AudioSystem.getAudioInputStream(sound)) {
                    AudioFormat format = stream.getFormat();
                    samples = stream.readAllBytes();
                    // Bound the amount of queued audio and check for mute every 10 ms.
                    chunk = Math.max(1, (int) (format.getFrameRate() / 100)) * format.getFrameSize();
                    line = output.line(format);
                    line.open(format, 4 * chunk);
                }
            } catch (IOException | UnsupportedAudioFileException | LineUnavailableException
                     | RuntimeException unavailable) {
                release();
            }
        });
    }

    /** Start once at frame zero, even when the first request arrived during preparation. */
    void play() {
        if (worker.isShutdown()) return;
        prepare();
        int request = ++generation;
        worker.execute(() -> {
            if (line == null || request != generation) return;
            try {
                // A Clip can asynchronously stop a subsequent roll while draining its last
                // buffer. Here the animation owns the endpoint and writes are serialized.
                line.start();
                int offset = 0;
                while (request == generation && offset < samples.length) {
                    int written = line.write(samples, offset, Math.min(chunk, samples.length - offset));
                    if (written <= 0) break;
                    offset += written;
                }
            } catch (RuntimeException unavailable) {
                release();
            }
        });
    }

    /** Cancel pending writes and discard buffered frames on mute or animation completion. */
    void stop() {
        if (worker.isShutdown()) return;
        generation++;
        worker.execute(() -> {
            if (line == null) return;
            try {
                line.stop();
                line.flush();
            } catch (RuntimeException unavailable) {
                release();
            }
        });
    }

    /** Close the output even if the device failed during playback. */
    private void release() {
        if (line != null) {
            try {
                line.close();
            } finally {
                line = null;
            }
        }
    }

    /** Cancel pending audio, close the output on its owning thread and retire the worker. */
    @Override
    public void close() {
        if (worker.isShutdown()) return;
        stop();
        worker.execute(this::release);
        worker.shutdown();
    }
}
