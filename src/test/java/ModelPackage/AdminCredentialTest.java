package ModelPackage;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Salted password hash of the administrator (SRS FR-ADM-01, FR-ADM-02, FR-ADM-03, FR-SI-04).
 */
class AdminCredentialTest {

    private static final String PASSWORD = "Secret-123";

    @Test
    void correctPasswordIsAccepted() {
        assertTrue(AdminCredential.create(PASSWORD).verifyPassword(PASSWORD));
    }

    @Test
    void wrongPasswordIsRejected() {
        assertFalse(AdminCredential.create(PASSWORD).verifyPassword("Secret-124"));
    }

    @Test
    void passwordIsCaseSensitive() {
        assertFalse(AdminCredential.create(PASSWORD).verifyPassword("secret-123"));
    }

    @Test
    void passwordWithExtraSpaceIsRejected() {
        assertFalse(AdminCredential.create(PASSWORD).verifyPassword(PASSWORD + " "));
    }

    @Test
    void emptyOrMissingPasswordIsRejected() {
        AdminCredential credential = AdminCredential.create(PASSWORD);
        assertFalse(credential.verifyPassword(""));
        assertFalse(credential.verifyPassword(null));
    }

    @Test
    void emptyPasswordCannotBeSet() {
        assertThrows(IllegalArgumentException.class, () -> AdminCredential.create(""));
        assertThrows(IllegalArgumentException.class, () -> AdminCredential.create(null));
    }

    @Test
    void samePasswordGetsADifferentSaltEachTime() {
        AdminCredential first = AdminCredential.create(PASSWORD);
        AdminCredential second = AdminCredential.create(PASSWORD);
        assertNotEquals(first, second, "two credentials for one password must not share salt and hash");
        assertNotEquals(first.toFileText().split(":")[0], second.toFileText().split(":")[0]);
        assertTrue(second.verifyPassword(PASSWORD));
    }

    @Test
    void saltIs16BytesAndHashIs32Bytes() {
        AdminCredential credential = AdminCredential.create(PASSWORD);
        assertEquals(16, credential.getSaltLength());
        assertEquals(32, credential.getHashLength());
    }

    @Test
    void fileTextNeverContainsThePassword() {
        String text = AdminCredential.create(PASSWORD).toFileText();
        assertFalse(text.contains(PASSWORD));
        String[] parts = text.split(":");
        assertEquals(2, parts.length);
        for (String part : parts) {
            assertFalse(new String(Base64.getDecoder().decode(part), java.nio.charset.StandardCharsets.ISO_8859_1)
                    .contains(PASSWORD), "stored as plain text");
        }
    }

    @Test
    void fileTextReadsBackToTheSameCredential() {
        AdminCredential credential = AdminCredential.create(PASSWORD);
        AdminCredential read = AdminCredential.fromFileText(credential.toFileText());
        assertEquals(credential, read);
        assertTrue(read.verifyPassword(PASSWORD));
        assertFalse(read.verifyPassword("wrong"));
    }

    @Test
    void fileTextWithSurroundingLineBreaksIsAccepted() {
        AdminCredential credential = AdminCredential.create(PASSWORD);
        assertTrue(AdminCredential.fromFileText("\n  " + credential.toFileText() + "\r\n").verifyPassword(PASSWORD));
    }

    @Test
    void damagedFileTextIsRejected() {
        String valid = AdminCredential.create(PASSWORD).toFileText();
        assertThrows(IllegalArgumentException.class, () -> AdminCredential.fromFileText(null));
        assertThrows(IllegalArgumentException.class, () -> AdminCredential.fromFileText(""));
        assertThrows(IllegalArgumentException.class, () -> AdminCredential.fromFileText(valid.split(":")[0]));
        assertThrows(IllegalArgumentException.class, () -> AdminCredential.fromFileText(valid + ":extra"));
        assertThrows(IllegalArgumentException.class, () -> AdminCredential.fromFileText("not base64!:also not"));
    }

    @Test
    void emptySaltOrHashIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new AdminCredential(new byte[0], new byte[32]));
        assertThrows(IllegalArgumentException.class, () -> new AdminCredential(new byte[16], null));
    }

    @Test
    void toStringDoesNotRevealTheSaltOrHash() {
        AdminCredential credential = AdminCredential.create(PASSWORD);
        String text = credential.toFileText();
        String printed = credential.toString();
        assertFalse(printed.contains(text.split(":")[0]));
        assertFalse(printed.contains(text.split(":")[1]));
    }
}
