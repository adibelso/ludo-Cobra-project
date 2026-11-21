package ModelPackage;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Developer tool for the default question bank (src/mvc/resources/data/questions.enc).
 * Not part of the application jar. After {@code mvn test-compile} run from the project folder:
 *
 * <pre>
 * java -cp target/classes:target/test-classes ModelPackage.QuestionBankTool encrypt questions.csv src/mvc/resources/data/questions.enc
 * java -cp target/classes:target/test-classes ModelPackage.QuestionBankTool decrypt src/mvc/resources/data/questions.enc questions.csv
 * </pre>
 *
 * (On Windows use {@code ;} instead of {@code :} in the class path.) The CSV must have the header
 * {@code id,level,question,answer1,answer2,answer3,answer4,correctAnswer}, saved as UTF-8.
 * Keep the plain CSV out of the repository.
 */
public final class QuestionBankTool {

    private QuestionBankTool() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 3 || !(args[0].equals("encrypt") || args[0].equals("decrypt"))) {
            System.err.println("Usage: QuestionBankTool encrypt|decrypt <input> <output>");
            System.exit(2);
        }
        Path input = Path.of(args[1]);
        Path output = Path.of(args[2]);
        if (args[0].equals("encrypt")) {
            List<Question> bank = SysData.parseCsv(Files.readString(input, StandardCharsets.UTF_8));
            byte[] encrypted = SysData.encrypt(SysData.toCsv(bank).getBytes(StandardCharsets.UTF_8));
            // Load the encrypted result the way the game does, and refuse to write an invalid bank.
            Path checkFolder = Files.createTempDirectory("cobra-bank");
            Files.write(checkFolder.resolve("questions.enc"), encrypted);
            SysData check = new SysData(checkFolder);
            check.loadQuestions();
            List<String> errors = check.validateQuestionBank();
            if (!errors.isEmpty()) {
                errors.forEach(System.err::println);
                System.exit(1);
            }
            Files.write(output, encrypted);
            System.out.println("Encrypted " + check.getQuestions().size() + " questions into " + output);
        } else {
            Files.writeString(output,
                    new String(SysData.decrypt(Files.readAllBytes(input)), StandardCharsets.UTF_8),
                    StandardCharsets.UTF_8);
            System.out.println("Decrypted into " + output);
        }
    }
}
