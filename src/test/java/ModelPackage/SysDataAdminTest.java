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

    /** Password of the default admin.dat packed in the jar; documented in the administrator guide. */
    private static final String DEFAULT_PASSWORD = "CobraAdmin2026";

    @TempDir
    Path folder;

    @Test
    void nobodyIsLoggedInAtStart() {
        assertFalse(new SysData(folder).isAdminAuthenticated());
    }

    @Test
    void defaultPasswordLogsInAndCopiesTheDefaultFile() throws Exception {
        SysData data = new SysData(folder);
        assertTrue(data.loginAdmin(DEFAULT_PASSWORD));
        assertTrue(data.isAdminAuthenticated());

        Path file = folder.resolve("admin.dat");
        assertTrue(Files.exists(file));
        assertFalse(Files.readString(file, StandardCharsets.UTF_8).contains(DEFAULT_PASSWORD),
                "the password must not be stored as plain text");
    }

    @Test
    void wrongPasswordDoesNotLogIn() {
        SysData data = new SysData(folder);
        assertFalse(data.loginAdmin("cobraadmin2026"));
        assertFalse(data.isAdminAuthenticated());
    }

    @Test
    void wrongPasswordEndsAnEarlierSession() {
        SysData data = new SysData(folder);
        data.loginAdmin(DEFAULT_PASSWORD);
        assertFalse(data.loginAdmin("guess"));
        assertFalse(data.isAdminAuthenticated());
    }

    @Test
    void logoutEndsTheSessionAndLoginIsNeededAgain() {
        SysData data = new SysData(folder);
        data.loginAdmin(DEFAULT_PASSWORD);
        data.logoutAdmin();
        assertFalse(data.isAdminAuthenticated());
        assertTrue(data.loginAdmin(DEFAULT_PASSWORD));
    }

    @Test
    void credentialInTheDataFolderIsUsedInsteadOfTheDefault() throws Exception {
        Files.writeString(folder.resolve("admin.dat"), AdminCredential.create("other-password").toFileText());
        SysData data = new SysData(folder);
        assertFalse(data.loginAdmin(DEFAULT_PASSWORD));
        assertTrue(data.loginAdmin("other-password"));
    }

    @Test
    void damagedFileIsReportedAndNobodyIsLoggedIn() throws Exception {
        Files.writeString(folder.resolve("admin.dat"), "damaged");
        SysData data = new SysData(folder);
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> data.loginAdmin(DEFAULT_PASSWORD));
        assertTrue(error.getMessage().contains("damaged"));
        assertFalse(data.isAdminAuthenticated());
    }
}
