package ViewPackage;

import org.junit.jupiter.api.Test;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import java.awt.Font;

import static org.junit.jupiter.api.Assertions.*;

/** Check the offline assets without opening a window or requiring an audio device. */
class GameplayResourcesTest {
    @Test
    void bundledGameplayFontCanRenderFinishBadge() throws Exception {
        try (var stream = MainApp.class.getResourceAsStream("/fonts/Fredoka.ttf")) {
            assertNotNull(stream);
            Font font = Font.createFont(Font.TRUETYPE_FONT, stream);
            assertEquals("Fredoka", font.getFamily());
            assertEquals(-1, font.canDisplayUpTo("FINISH"));
        }
    }

    @Test
    void bundledDiceSoundIsPlayablePcmForOneRoll() throws Exception {
        var resource = DiceSound.class.getResource("/audio/dice-roll.wav");
        assertNotNull(resource);
        try (var sound = AudioSystem.getAudioInputStream(resource)) {
            AudioFormat format = sound.getFormat();
            assertEquals(AudioFormat.Encoding.PCM_SIGNED, format.getEncoding());
            assertEquals(1, format.getChannels());
            assertEquals(16, format.getSampleSizeInBits());
            int bytes = sound.readAllBytes().length;
            assertEquals(sound.getFrameLength() * format.getFrameSize(), bytes);
            assertEquals(1.0, sound.getFrameLength() / format.getFrameRate(), 0.1);
        }
    }
}
