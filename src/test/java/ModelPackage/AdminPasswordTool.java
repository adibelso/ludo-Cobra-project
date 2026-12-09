package ModelPackage;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Developer tool for the default administrator credential (src/mvc/resources/data/admin.dat).
 * Not part of the application jar. After {@code mvn test-compile} run from the project folder:
 *
 * <pre>
 * java -cp target/classes:target/test-classes ModelPackage.AdminPasswordTool &lt;password&gt; src/mvc/resources/data/admin.dat
 * </pre>
 *
 * (On Windows use {@code ;} instead of {@code :} in the class path.) Only the salt and the hash
 * are written (FR-ADM-03). A computer that already ran the game keeps its copy in
 * {@code ~/.cobra-ludo/admin.dat}; delete that copy to get the new default.
 */
public final class AdminPasswordTool {

    private AdminPasswordTool() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2 || args[0].isEmpty()) {
            System.err.println("Usage: AdminPasswordTool <password> <output admin.dat>");
            System.exit(2);
        }
        AdminCredential credential = AdminCredential.create(args[0]);
        if (!AdminCredential.fromFileText(credential.toFileText()).verifyPassword(args[0])) {
            System.err.println("The new credential does not accept the password; nothing was written.");
            System.exit(1);
        }
        Files.writeString(Path.of(args[1]), credential.toFileText() + "\n", StandardCharsets.UTF_8);
        System.out.println("Wrote the administrator credential to " + args[1]);
    }
}
