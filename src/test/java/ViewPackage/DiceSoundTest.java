package ViewPackage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.lang.reflect.Proxy;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;

import static org.junit.jupiter.api.Assertions.*;

/** Exercise the real bundled recording and worker without requiring a host mixer. */
@Timeout(10)
class DiceSoundTest {
    private final BlockingQueue<String> events = new LinkedBlockingQueue<>();
    private final CountDownLatch opening = new CountDownLatch(1);
    private final CountDownLatch ready = new CountDownLatch(1);

    /** Record device calls and allow the test to control when the line becomes available. */
    private DiceSound sound() {
        return new DiceSound(format -> (SourceDataLine) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{SourceDataLine.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "open" -> {
                            opening.countDown();
                            ready.await();
                        }
                        case "write" -> {
                            if ((int) args[1] == 0) events.add("frame zero");
                            return args[2];
                        }
                        default -> events.add(method.getName());
                    }
                    return null;
                }));
    }

    @Test
    void firstRollDuringDeviceOpenStartsOnceFromFrameZero() throws InterruptedException {
        try (var dice = sound()) {
            dice.prepare();
            dice.prepare();
            opening.await();
            dice.play();
            ready.countDown();
            assertEquals("start", events.take());
            assertEquals("frame zero", events.take());
        } finally {
            ready.countDown();
        }
        assertShutdown();
    }

    @Test
    void immediateNextRollFlushesPreviousOutputBeforeStarting() throws InterruptedException {
        ready.countDown();
        try (var dice = sound()) {
            for (int i = 0; i < 200; i++) {
                dice.play();
                assertEquals("start", events.take());
                assertEquals("frame zero", events.take());
                dice.stop();
                assertEquals("stop", events.take());
                assertEquals("flush", events.take());
            }
        }
        assertShutdown();
    }

    @Test
    void muteDuringOpenCancelsPendingRollButAllowsNextRoll() throws InterruptedException {
        try (var dice = sound()) {
            dice.play();
            opening.await();
            dice.stop();
            dice.play();
            ready.countDown();
            assertEquals("stop", events.take());
            assertEquals("flush", events.take());
            assertEquals("start", events.take());
            assertEquals("frame zero", events.take());
        } finally {
            ready.countDown();
        }
        assertShutdown();
    }

    @Test
    void leavingDuringOpenCancelsPlaybackAndReleasesOnce() throws InterruptedException {
        var dice = sound();
        dice.play();
        opening.await();
        dice.close();
        dice.close();
        dice.play();
        ready.countDown();
        assertShutdown();
    }

    @Test
    void unavailableDeviceDoesNotPreventSubsequentRollsOrExit() throws InterruptedException {
        try (var dice = new DiceSound(format -> {
            opening.countDown();
            throw new LineUnavailableException();
        })) {
            dice.play();
            opening.await();
            dice.stop();
            dice.play();
        }
    }

    private void assertShutdown() throws InterruptedException {
        assertEquals("stop", events.take());
        assertEquals("flush", events.take());
        assertEquals("close", events.take());
        assertTrue(events.isEmpty());
    }
}
