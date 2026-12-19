package ViewPackage;

import ModelPackage.Difficulty;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class SpecialSquareIconTest {
    @ParameterizedTest
    @CsvSource({
            "EASY,   153D30, 32B875, 80F5B6",
            "MEDIUM, 493713, F5B928, FFDA73",
            "HARD,   481C29, EF5363, FF8999"
    })
    void questionUsesItsOwnLevelAndCenteredGlyph(Difficulty level, String fill, String edge, String ink) {
        Group tile = SpecialSquareIcon.question(level, 38);
        assertTile(tile, 38, fill, edge);
        Text mark = (Text) tile.getChildren().get(1);
        assertEquals("?", mark.getText());
        assertEquals(Color.web(ink), mark.getFill());
        var bounds = mark.getBoundsInParent();
        assertEquals(19, bounds.getCenterX(), .1);
        assertEquals(19, bounds.getCenterY(), .1);
        assertEquals(38 * .63, bounds.getHeight(), .1);
    }

    @ParameterizedTest
    @ValueSource(ints = {20, 38})
    void giftFitsInsideBothLegendAndBoard(int size) {
        Group tile = SpecialSquareIcon.surprise(size);
        assertTile(tile, size, "321D38", "C875AB");
        var outline = (javafx.scene.shape.SVGPath) tile.getChildren().get(1);
        assertEquals(Color.web("F09ACA"), outline.getStroke());
        assertEquals(Color.web("49243E"), outline.getFill());
        var gift = tile.localToParent(outline.getBoundsInParent());
        assertEquals(size / 2.0, gift.getCenterX(), .1);
        assertEquals(size / 2.0, gift.getCenterY(), .5);
        assertEquals(.625, gift.getHeight() / size, .025);
        assertEquals(.625, gift.getWidth() / size, .025);
    }

    private static void assertTile(Group tile, int size, String fill, String edge) {
        assertTrue(tile.isMouseTransparent());
        assertEquals(size, tile.getBoundsInParent().getWidth(), .01);
        assertEquals(size, tile.getBoundsInParent().getHeight(), .01);
        Rectangle base = (Rectangle) tile.getChildren().get(0);
        assertEquals(Color.web(fill), base.getFill());
        assertEquals(Color.web(edge), base.getStroke());
        assertEquals(1.5, base.getStrokeWidth());
    }
}
