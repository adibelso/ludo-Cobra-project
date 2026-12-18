package ViewPackage;

import ModelPackage.SurpriseType;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SurpriseDialogTest {
    @ParameterizedTest
    @CsvSource({
            "DIRECT_HOME, The piece goes straight home.",
            "RETURN_CASTLE, The piece returns to the castle.",
            "BACK_THREE, The piece attempts to move back three squares."
    })
    void pieceEffectsAlsoDescribeAnOpponentsPieceAfterSetback(SurpriseType type, String expected) {
        assertEquals(expected, SurpriseDialog.effectMessage(type));
    }
}
