package ModelPackage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Administrator session through SysData (SRS FR-ADM-01, FR-ADM-02, FR-ADM-04, FR-SI-04,
 * NFR-SEC-02, NFR-REL-01).
 */
class SysDataAdminTest {

    // Test-only credentials are confined to the JUnit temporary directory.
    private static final String TEST_PASSWORD = "Temporary-login-fixture";

    private SysData withTestCredential() throws Exception {
        Files.writeString(folder.resolve("admin.dat"), AdminCredential.create(TEST_PASSWORD).toFileText());
        return new SysData(folder);
    }

    @TempDir
    Path folder;

    @Test
    void nobodyIsLoggedInAtStart() {
        assertFalse(new SysData(folder).isAdminAuthenticated());
    }

    @Test
    void defaultPasswordLogsInAndCopiesTheDefaultFile() throws Exception {
        SysData data = new SysData(folder);
        // Verify the actual packaged file without publishing its password in the test suite.
        String releasePassword = System.getenv("COBRA_TEST_ADMIN_PASSWORD");
        if (releasePassword != null) {
            assertTrue(data.loginAdmin(releasePassword));
            assertTrue(data.isAdminAuthenticated());
            assertFalse(Files.readString(folder.resolve("admin.dat")).contains(releasePassword));
        } else {
            assertFalse(data.loginAdmin(""));
        }
        Path file = folder.resolve("admin.dat");
        try (var bundled = SysData.class.getResourceAsStream(SysData.DEFAULT_ADMIN_RESOURCE)) {
            assertNotNull(bundled);
            assertArrayEquals(bundled.readAllBytes(), Files.readAllBytes(file));
        }
        AdminCredential.fromFileText(Files.readString(file));
        data = withTestCredential();
        assertTrue(data.loginAdmin(TEST_PASSWORD));
        assertTrue(data.isAdminAuthenticated());
        assertTrue(Files.exists(file));
        assertFalse(Files.readString(file, StandardCharsets.UTF_8).contains(TEST_PASSWORD),
                "the password must not be stored as plain text");
    }

    @Test
    void wrongPasswordDoesNotLogIn() throws Exception {
        SysData data = withTestCredential();
        assertFalse(data.loginAdmin(TEST_PASSWORD.toLowerCase(java.util.Locale.ROOT)));
        assertFalse(data.isAdminAuthenticated());
    }

    @Test
    void wrongPasswordEndsAnEarlierSession() throws Exception {
        SysData data = withTestCredential();
        assertTrue(data.loginAdmin(TEST_PASSWORD));
        assertFalse(data.loginAdmin("guess"));
        assertFalse(data.isAdminAuthenticated());
    }

    @Test
    void logoutEndsTheSessionAndLoginIsNeededAgain() throws Exception {
        SysData data = withTestCredential();
        assertTrue(data.loginAdmin(TEST_PASSWORD));
        data.logoutAdmin();
        assertFalse(data.isAdminAuthenticated());
        assertTrue(data.loginAdmin(TEST_PASSWORD));
    }

    @Test
    void credentialInTheDataFolderIsUsedInsteadOfTheDefault() throws Exception {
        Files.writeString(folder.resolve("admin.dat"), AdminCredential.create("other-password").toFileText());
        SysData data = new SysData(folder);
        assertFalse(data.loginAdmin(TEST_PASSWORD));
        assertTrue(data.loginAdmin("other-password"));
    }

    @Test
    void failedDefaultCopiesReportEachFileWhileKeepingBundledDataUsable() throws Exception {
        Path unavailable = Files.createFile(folder.resolve("not-a-directory"));
        SysData data = new SysData(unavailable);

        assertFalse(data.loadQuestions().isEmpty());
        assertTrue(data.pollInstallationWarning().contains("questions.enc"));
        assertNull(data.pollInstallationWarning());
        assertFalse(data.loginAdmin("invalid-test-password"));
        assertTrue(data.pollInstallationWarning().contains("admin.dat"));
        assertNull(data.pollInstallationWarning());
        assertEquals(0, Files.size(unavailable));
    }

    @Test
    void damagedFileIsReportedAndNobodyIsLoggedIn() throws Exception {
        Files.writeString(folder.resolve("admin.dat"), "damaged");
        SysData data = new SysData(folder);
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> data.loginAdmin(TEST_PASSWORD));
        assertTrue(error.getMessage().contains("damaged"));
        assertFalse(error.getMessage().contains(folder.toString()));
        assertFalse(data.isAdminAuthenticated());
    }
}
