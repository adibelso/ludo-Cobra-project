package ModelPackage;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

/**
 * Singleton: the only access to questions.enc, history.csv and admin.dat.
 * SRS: DC-05, FR-SI-03 (question bank loaded at startup), NFR-SEC-01 (bank stored encrypted),
 * NFR-REL-01 (a missing or invalid file is reported, the application keeps running),
 * NFR-POR-01 (no machine-specific paths).
 *
 * <p>The files live in {@code ~/.cobra-ludo}. On the first run the default question bank
 * ({@code /data/questions.enc}) and administrator credential ({@code /data/admin.dat}) packed in
 * the jar are copied there, so later changes made by the administrator are kept between runs.</p>
 *
 * <p>{@code questions.enc} is the question CSV (header
 * {@code id,level,question,answer1,answer2,answer3,answer4,correctAnswer}, correctAnswer 1–4)
 * encrypted with AES-GCM: a 12-byte random IV followed by the ciphertext and its tag.</p>
 *
 * <p>Owner: Roni &middot; first needed in iteration 2. History methods: Daria &middot; iteration 3.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class SysData {
    private static SysData instance;
    private volatile List<Question> questions;
    private boolean questionBankLoaded;
    private String installationWarning;
    private static final int MIN_QUESTIONS = 30;
    private AdminCredential adminCredential;
    private boolean adminAuthenticated;
    private static final String QUESTIONS_FILE = "questions.enc";
    private static final String HISTORY_FILE = "history.csv";
    private static final String ADMIN_FILE = "admin.dat";

    /** Default question bank packed in the jar. */
    static final String DEFAULT_QUESTIONS_RESOURCE = "/data/" + QUESTIONS_FILE;
    /** Default administrator credential packed in the jar (FR-ADM-01: one predefined account). */
    static final String DEFAULT_ADMIN_RESOURCE = "/data/" + ADMIN_FILE;
    static final String CSV_HEADER = "id,level,question,answer1,answer2,answer3,answer4,correctAnswer";
    /**
     * Header row of {@code history.csv}: the course template [4] (DC-06, FR-HIS-01). Fields may be
     * added at the end only. {@code GameRecord.toCsvRow()} writes its fields in this order.
     */
    public static final String HISTORY_HEADER =
            "gameID,difficulty,timestamp(DD/MM/YYYY; HH:MM:SS),1st_place_name,2nd_place_name,"
                    + "3rd_place_name,4rd_place_name,game_duration(HH:MM:SS)";
    private static final String LEGACY_HISTORY_HEADER =
            "gameID,difficulty,timestamp,1st_place_name,2nd_place_name,3rd_place_name,4th_place_name,game_duration";

    /** Rows skipped by the last {@link #loadHistory()} (NFR-REL-02). */
    private int skippedHistoryRows;
    private static final int CSV_COLUMNS = 8;

    private static final String CIPHER = "AES/GCM/NoPadding";
    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;
    /** Fixed application key: keeps the bank unreadable as plain text (NFR-SEC-01). */
    private static final byte[] KEY = {
        0x43, 0x4F, 0x42, 0x52, 0x41, 0x2D, 0x4C, 0x75,
        0x64, 0x6F, 0x2D, 0x51, 0x42, 0x61, 0x6E, 0x6B
    };

    private final Path dataDirectory;

    /** Uses the application data directory under the current user profile. */
    private SysData() {
        this(Path.of(System.getProperty("user.home"), ".cobra-ludo"));
    }

    /**
     * Creates an instance on another data folder. Only for tests; the application uses {@link #getInstance()}.
     *
     * @param dataDirectory directory for local game data
     */
    SysData(Path dataDirectory) {
        this.dataDirectory = dataDirectory;
        this.questions = List.of();
    }

    /** {@return shared store for the current user profile} */
    public static synchronized SysData getInstance() {
        if (instance == null) {
            instance = new SysData();
        }
        return instance;
    }

    /**
     * FR-SI-03: reads and decrypts the question bank. If the data folder has no bank yet, the
     * default bank from the jar is copied there first.
     *
     * @return the loaded questions (unmodifiable)
     * @throws IllegalStateException with a message for the user if the file is missing,
     *                               cannot be decrypted or is not in the expected format;
     *                               the previously loaded questions are kept
     */
    synchronized List<Question> loadQuestions() {
        questionBankLoaded = false;
        decryptQuestions();
        questionBankLoaded = true;
        return questions;
    }

    /** {@return the questions loaded last (unmodifiable; empty before the first successful load)} */
    List<Question> getQuestions() {
        return questions;
    }

    /** Loads the encrypted bank for game setup without exposing any questions to the caller.
     *
     * @throws IllegalStateException if the bank cannot be loaded
     */
    public void initializeQuestionBank() {
        loadQuestions();
    }

    /**
     * Provides the wizard with the current immutable snapshot during an administrator session.
     *
     * @return questions and answer keys for the management table
     * @throws IllegalStateException if logged out or the last load failed
     */
    public synchronized List<Question> getQuestionsForAdmin() {
        if (!isAdminAuthenticated()) {
            throw new IllegalStateException("Log in as administrator to view the question bank.");
        }
        if (!questionBankLoaded) {
            throw new IllegalStateException("Load the question bank before viewing it.");
        }
        return questions;
    }

    /**
     * Adds a question and returns any validation errors. An empty list means it was saved.
     *
     * @param question question to validate or persist
     * @return validation errors, or an empty list when saved
     */
    public synchronized List<String> addQuestion(Question question) {
        List<String> errors = questionWriteErrors(question);
        if (!errors.isEmpty()) {
            return errors;
        }
        if (questionIndex(question.getId()) >= 0) {
            return List.of("This question ID is already in use.");
        }
        List<Question> candidate = new ArrayList<>(questions);
        candidate.add(question);
        return saveQuestionChange(candidate);
    }

    /**
     * Updates the question with the supplied ID and returns any validation errors.
     *
     * @param question question to validate or persist
     * @return validation errors, or an empty list when saved
     */
    public synchronized List<String> updateQuestion(Question question) {
        List<String> errors = questionWriteErrors(question);
        if (!errors.isEmpty()) {
            return errors;
        }
        int index = questionIndex(question.getId());
        if (index < 0) {
            return List.of("This question could not be found.");
        }
        List<Question> candidate = new ArrayList<>(questions);
        candidate.set(index, question);
        return saveQuestionChange(candidate);
    }

    /**
     * Removes a question only if the resulting bank meets the size and difficulty rules.
     *
     * @param id question identifier
     * @return reasons for rejection, or an empty list after deletion
     */
    public synchronized List<String> deleteQuestion(int id) {
        List<String> errors = questionWriteErrors();
        if (!errors.isEmpty()) {
            return errors;
        }
        int index = questionIndex(id);
        if (index < 0) {
            return List.of("This question could not be found.");
        }
        if (questions.size() <= MIN_QUESTIONS) {
            return List.of("At least " + MIN_QUESTIONS + " questions must remain.");
        }
        List<Question> candidate = new ArrayList<>(questions);
        candidate.remove(index);
        return saveQuestionChange(candidate);
    }

    /**
     * Checks login and bank readiness before a write.
     *
     * @return problems preventing this write, or an empty list
     */
    private List<String> questionWriteErrors() {
        if (!isAdminAuthenticated()) {
            return List.of("Log in as administrator to change the question bank.");
        }
        if (!questionBankLoaded) {
            return List.of("Load the question bank successfully before making changes.");
        }
        return List.of();
    }

    /**
     * Checks login and bank readiness before validating the proposed question.
     *
     * @param question question to validate or persist
     * @return problems preventing this write, or an empty list
     */
    private List<String> questionWriteErrors(Question question) {
        List<String> errors = questionWriteErrors();
        if (!errors.isEmpty()) {
            return errors;
        }
        if (question == null) {
            return List.of("Question details are missing.");
        }
        return question.validate();
    }

    /**
     * Finds a question by its stable identifier.
     *
     * @param id question identifier
     * @return position in the loaded bank, or -1 for an unknown ID
     */
    private int questionIndex(int id) {
        for (int index = 0; index < questions.size(); index++) {
            if (questions.get(index).getId() == id) {
                return index;
            }
        }
        return -1;
    }

    /**
     * Persists the proposed bank before publishing it and returns any validation or save errors.
     *
     * @param candidate proposed complete bank after the edit
     * @return validation errors, or an empty list after a successful save
     */
    private List<String> saveQuestionChange(List<Question> candidate) {
        for (Difficulty level : Difficulty.values()) {
            if (candidate.stream().noneMatch(question -> question.getLevel() == level)) {
                return List.of("At least one question must remain at the " + level + " level.");
            }
        }
        List<Question> snapshot = List.copyOf(candidate);
        encryptQuestions(snapshot);
        questions = snapshot;
        return List.of();
    }

    /**
     * FR-QM-02: checks every loaded question and that no two questions share an ID.
     *
     * @return the problems found, each starting with the question ID; empty if the bank is valid
     */
    public List<String> validateQuestionBank() {
        List<String> errors = new ArrayList<>();
        Set<Integer> ids = new HashSet<>();
        for (Question question : questions) {
            for (String error : question.validate()) {
                errors.add("Question " + question.getId() + ": " + error);
            }
            if (!ids.add(question.getId())) {
                errors.add("Question " + question.getId() + ": ID is used by another question");
            }
        }
        return errors;
    }

    /**
     * Writes the current questions to {@code questions.enc}, encrypted.
     *
     * @throws IllegalStateException if unauthorized, the bank is not loaded or the write fails
     */
    public synchronized void saveQuestions() {
        List<String> errors = questionWriteErrors();
        if (!errors.isEmpty()) {
            throw new IllegalStateException(errors.get(0));
        }
        encryptQuestions(questions);
    }

    /**
     * FR-HIS-03, NFR-REL-02: reads every saved game from {@code history.csv}, oldest first.
     * A missing file means no games yet. Rows that cannot be read are skipped, and the valid
     * rows are still returned.
     *
     * @return the saved games in file order; empty if there are none
     * @throws IllegalStateException with a message for the user if the file exists but cannot be
     *                               read (NFR-REL-01)
     */
    public List<GameRecord> loadHistory() {
        return loadHistory(GameRecord::fromCsvRow);
    }

    /**
     * Reads {@code history.csv} with the given row parser. {@link #loadHistory()} passes
     * {@code GameRecord::fromCsvRow}; tests pass a stub parser, so this method can be tested
     * without the real {@code GameRecord} (Practice 5: stubs).
     *
     * <p>Rules: the first line is skipped if it is the header; blank lines are ignored; a row whose
     * parser throws an exception or returns null, or whose bytes are not valid UTF-8, is skipped
     * and counted (NFR-REL-02).</p>
     *
     * @param parser turns one CSV row into a record
     * @return the records of the valid rows, in file order
     * @throws IllegalArgumentException if {@code parser} is null
     * @throws IllegalStateException    if the file exists but cannot be read
     */
    synchronized List<GameRecord> loadHistory(Function<String, GameRecord> parser) {
        if (parser == null) {
            throw new IllegalArgumentException("parser must not be null");
        }
        skippedHistoryRows = 0;   // the count belongs to this load only, also when there is no file
        Path file = historyFile();
        if (!Files.exists(file)) {
            return List.of();
        }
        List<String> lines;
        try {
            lines = readHistoryLines(file);
        } catch (IOException e) {
            throw new IllegalStateException("The game history could not be read. Check the file and its permissions.", e);
        }
        List<GameRecord> records = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank() || (i == 0 && isHistoryHeader(line))) {
                continue;
            }
            GameRecord record;
            try {
                record = parser.apply(line);
            } catch (RuntimeException malformedRow) {
                record = null;
            }
            if (record == null) {
                skippedHistoryRows++;
            } else {
                records.add(record);
            }
        }
        return records;
    }

    /**
     * {@return how many rows the last {@link #loadHistory()} skipped because they could not be read
     *         (NFR-REL-02), so the Game History screen can tell the user}
     */
    public int getSkippedHistoryRows() {
        return skippedHistoryRows;
    }

    /** True if the line is the header row; a UTF-8 byte order mark and spaces are ignored. */
    /**
     * NFR-REL-02: reads the history file line by line. A line whose bytes are not valid UTF-8 (for
     * example after the file was saved by another program) is counted as skipped, so one damaged
     * line cannot make the whole history unreadable.
     *
     * @param file local data path
     * @return decoded lines with malformed records isolated
     * @throws IOException if the history file cannot be read
     */
    private List<String> readHistoryLines(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        List<String> lines = new ArrayList<>();
        int start = 0;
        for (int end = 0; end <= bytes.length; end++) {
            if (end < bytes.length && bytes[end] != '\n') {
                continue;
            }
            int length = end - start;
            if (length > 0 && bytes[start + length - 1] == '\r') {
                length--;                         // a line saved on Windows ends with \r\n
            }
            if (end < bytes.length || length > 0) {
                try {
                    lines.add(StandardCharsets.UTF_8.newDecoder()
                            .decode(ByteBuffer.wrap(bytes, start, length)).toString());
                } catch (CharacterCodingException malformedLine) {
                    skippedHistoryRows++;
                }
            }
            start = end + 1;
        }
        return lines;
    }

    /**
     * Recognises course and legacy headers before parsing data rows.
     *
     * @param line candidate history header
     * @return true for a recognised history header
     */
    private static boolean isHistoryHeader(String line) {
        String text = line.startsWith("\uFEFF") ? line.substring(1) : line;
        String compact = text.replace(" ", "");
        return compact.equalsIgnoreCase(HISTORY_HEADER.replace(" ", ""))
                || compact.equalsIgnoreCase(LEGACY_HISTORY_HEADER);
    }

    /**
     * FR-SI-02, FR-HIS-01, FR-HIS-02: adds one completed game to {@code history.csv} as a new row,
     * keeping every existing record. Only finished games reach this method (see
     * {@code GameManager.finishGame}).
     *
     * @param record the completed game
     * @throws IllegalArgumentException if {@code record} is null
     * @throws IllegalStateException    with a message for the user if the file cannot be written;
     *                                  the existing history is left unchanged (NFR-REL-03)
     */
    public void appendGameRecord(GameRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("record must not be null");
        }
        appendHistoryRow(record.toCsvRow());
    }

    /**
     * Appends one CSV row to {@code history.csv}. If the file is missing or empty, the header row is
     * written first (FR-HIS-04).
     *
     * <p>Safe write (NFR-REL-03): the old content and the new row are written to a temporary file
     * in the same folder, which then replaces {@code history.csv} in one step. If anything fails,
     * the temporary file is deleted and {@code history.csv} is not touched.</p>
     *
     * @param row one CSV row without a line break
     * @throws IllegalArgumentException if the row is blank or contains a line break
     * @throws IllegalStateException    with a message for the user if the file cannot be written
     */
    synchronized void appendHistoryRow(String row) {
        if (row == null || row.isBlank() || row.contains("\n") || row.contains("\r")) {
            throw new IllegalArgumentException("A history row must be one non-empty line.");
        }
        Path file = historyFile();
        try {
            Files.createDirectories(dataDirectory);
            requireWritable(file, "The game could not be saved to history.");
            // The earlier history is copied byte for byte, so a damaged row cannot stop the save
            // and is never changed (NFR-REL-02, NFR-REL-03).
            byte[] existing = Files.exists(file) ? Files.readAllBytes(file) : new byte[0];
            ByteArrayOutputStream content = new ByteArrayOutputStream();
            if (isBlank(existing)) {
                content.writeBytes((HISTORY_HEADER + "\n").getBytes(StandardCharsets.UTF_8)); // FR-HIS-04
            } else {
                content.writeBytes(existing);
                if (existing[existing.length - 1] != '\n') {
                    content.write('\n');
                }
            }
            content.writeBytes((row + "\n").getBytes(StandardCharsets.UTF_8));
            Path temporary = Files.createTempFile(dataDirectory, "history-", ".tmp");
            try {
                Files.write(temporary, content.toByteArray());
                Files.move(temporary, file,
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException failure) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException cleanupFailure) {
                    failure.addSuppressed(cleanupFailure);
                }
                throw failure;
            }
        } catch (IOException e) {
            throw new IllegalStateException(
                    "The game could not be saved to history. Check the file and its permissions.", e);
        }
    }

    /**
     * True if the bytes are empty or only spaces, tabs and line breaks.
     *
     * @param bytes raw history file contents
     * @return true if no meaningful history content is present
     */
    private static boolean isBlank(byte[] bytes) {
        for (byte b : bytes) {
            if (b != ' ' && b != '\t' && b != '\r' && b != '\n') {
                return false;
            }
        }
        return true;
    }

    /**
     * The history file in the data folder ({@code ~/.cobra-ludo/history.csv}).
     *
     * @return path to the current profile's history CSV
     */
    Path historyFile() {
        return dataDirectory.resolve(HISTORY_FILE);
    }

    /**
     * FR-ADM-02: checks the administrator password. The credential is read from {@code admin.dat}
     * at every login (SRS 3.4). A wrong password also ends any earlier session.
     *
     * @param password the entered password
     * @return true if the password is correct and the administrator is now logged in
     * @throws IllegalStateException with a message for the user if {@code admin.dat} is missing,
     *                               cannot be read or is damaged (NFR-REL-01); nobody is logged in
     */
    public synchronized boolean loginAdmin(String password) {
        adminAuthenticated = false;
        adminCredential = loadAdminCredential();
        adminAuthenticated = adminCredential.verifyPassword(password);
        return adminAuthenticated;
    }

    /**
     * FR-ADM-04: ends the administrator session, e.g. when the wizard closes.
     */
    public synchronized void logoutAdmin() {
        adminAuthenticated = false;
    }

    /**
     * NFR-SEC-02: SysData checks this before it changes question data.
     *
     * @return true while the administrator is logged in
     */
    public synchronized boolean isAdminAuthenticated() {
        return adminAuthenticated;
    }

    /**
     * FR-SI-04: reads the administrator credential. If the data folder has no {@code admin.dat}
     * yet, the default one packed in the jar is copied there first.
     *
     * @return credential read from the local or bundled file
     */
    private AdminCredential loadAdminCredential() {
        Path file = dataDirectory.resolve(ADMIN_FILE);
        String text;
        try {
            byte[] content = Files.exists(file)
                    ? Files.readAllBytes(file)
                    : installDefaultFile(DEFAULT_ADMIN_RESOURCE, file);
            text = new String(content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("The administrator file could not be read. Check the file and its permissions.", e);
        }
        try {
            return AdminCredential.fromFileText(text);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                    "The administrator file " + file.getFileName() + " is damaged. Restore it to log in.", e);
        }
    }

    /**
     * Atomic replacement can overwrite a read-only file when its directory is writable.
     *
     * @param file local data path
     * @param message error message for a denied write
     */
    private static void requireWritable(Path file, String message) {
        if (Files.exists(file) && !Files.isWritable(file)) {
            throw new IllegalStateException(message + " Allow writing to " + file.getFileName() + ".");
        }
    }

    /**
     * Writes the supplied bank as encrypted CSV to the local question file.
     *
     * @param bank question snapshot to serialize
     */
    private void encryptQuestions(List<Question> bank) {
        try {
            Files.createDirectories(dataDirectory);
            requireWritable(dataDirectory.resolve(QUESTIONS_FILE), "The question bank could not be saved.");
            byte[] encrypted = encrypt(toCsv(bank).getBytes(StandardCharsets.UTF_8));
            Path temporary = Files.createTempFile(dataDirectory, "questions-", ".tmp");
            try {
                Files.write(temporary, encrypted);
                Files.move(temporary, dataDirectory.resolve(QUESTIONS_FILE),
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException failure) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException cleanupFailure) {
                    failure.addSuppressed(cleanupFailure);
                }
                throw failure;
            }
        } catch (IOException e) {
            throw new IllegalStateException("The question bank could not be saved. Check the file and its permissions.", e);
        }
    }

    /** Loads and decodes the local bank or its bundled fallback. */
    private void decryptQuestions() {
        Path file = dataDirectory.resolve(QUESTIONS_FILE);
        byte[] encrypted;
        try {
            encrypted = Files.exists(file)
                    ? Files.readAllBytes(file)
                    : installDefaultFile(DEFAULT_QUESTIONS_RESOURCE, file);
        } catch (IOException e) {
            throw new IllegalStateException("The question bank could not be read. Check the file and its permissions.", e);
        }
        String csv;
        try {
            csv = new String(decrypt(encrypted), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(
                    "The question bank file " + file.getFileName() + " is damaged or was not encrypted by COBRA Ludo.", e);
        }
        questions = Collections.unmodifiableList(parseCsv(csv));
    }

    /**
     * Copies a default file (question bank or administrator credential) from the jar into the data
     * folder. If the folder is not writable the default content is still returned, so the
     * application can run.
     *
     * @param resource classpath location of the bundled resource
     * @param file local data path
     * @return bytes read from the bundled default
     * @throws IOException if the bundled resource cannot be read
     */
    private byte[] installDefaultFile(String resource, Path file) throws IOException {
        byte[] content;
        try (InputStream in = SysData.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IOException("the default file " + resource + " is missing from the application");
            }
            content = in.readAllBytes();
        }
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, content);
        } catch (IOException failure) {
            installationWarning = "Could not save " + file.getFileName()
                    + ". Using the bundled copy in memory. Check data folder permissions.";
        }
        return content;
    }

    /** {@return a failed default-file installation notice once, or null if none is pending} */
    public synchronized String pollInstallationWarning() {
        String warning = installationWarning;
        installationWarning = null;
        return warning;
    }

    // ----- encryption (package-private for tests and the bank tool) -----

    /**
     * Returns the encrypted payload with the nonce needed to decrypt it.
     *
     * @param plain UTF-8 question CSV bytes
     * @return encrypted bank bytes including the initialization vector
     */
    static byte[] encrypt(byte[] plain) {
        try {
            byte[] iv = new byte[IV_LENGTH];
            new SecureRandom().nextBytes(iv);
            Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(KEY, "AES"), new GCMParameterSpec(TAG_BITS, iv));
            byte[] body = cipher.doFinal(plain);
            byte[] result = Arrays.copyOf(iv, IV_LENGTH + body.length);
            System.arraycopy(body, 0, result, IV_LENGTH, body.length);
            return result;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("AES-GCM is not available", e);
        }
    }

    /**
     * Authenticates and decodes a stored question bank.
     *
     * @param encrypted stored question bank bytes
     * @return decoded bank contents after authentication
     * @throws GeneralSecurityException if the data is too short, was changed or used another key
     */
    static byte[] decrypt(byte[] encrypted) throws GeneralSecurityException {
        if (encrypted.length <= IV_LENGTH) {
            throw new GeneralSecurityException("File too short");
        }
        Cipher cipher = Cipher.getInstance(CIPHER);
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(KEY, "AES"),
                new GCMParameterSpec(TAG_BITS, encrypted, 0, IV_LENGTH));
        return cipher.doFinal(encrypted, IV_LENGTH, encrypted.length - IV_LENGTH);
    }

    // ----- CSV format (package-private for tests and the bank tool) -----

    /**
     * Parses the question CSV. Field values may be quoted ("...") to contain commas, quotes ("")
     * or line breaks. The header row is required.
     *
     * @param csv decoded question bank text
     * @return questions reconstructed from the bank
     * @throws IllegalStateException naming the line of the first row that cannot be read
     */
    static List<Question> parseCsv(String csv) {
        List<List<String>> rows = splitCsv(csv);
        if (rows.isEmpty() || !String.join(",", rows.get(0)).trim().equalsIgnoreCase(CSV_HEADER)) {
            throw new IllegalStateException("The question bank has no valid header row.");
        }
        List<Question> result = new ArrayList<>();
        for (int index = 1; index < rows.size(); index++) {
            List<String> row = rows.get(index);
            if (row.size() == 1 && row.get(0).isBlank()) {
                continue;
            }
            String where = "The question bank row " + (index + 1);
            if (row.size() != CSV_COLUMNS) {
                throw new IllegalStateException(where + " has " + row.size() + " fields instead of " + CSV_COLUMNS + ".");
            }
            try {
                int id = Integer.parseInt(row.get(0).trim());
                Difficulty level = Difficulty.valueOf(row.get(1).trim().toUpperCase(Locale.ROOT));
                int correct = Integer.parseInt(row.get(7).trim()) - 1;
                result.add(new Question(id, row.get(2).trim(), level,
                        List.of(row.get(3).trim(), row.get(4).trim(), row.get(5).trim(), row.get(6).trim()),
                        correct));
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException(where + " has an invalid ID, level or correct answer.", e);
            }
        }
        return result;
    }

    /**
     * Serializes questions in file column order with CSV escaping.
     *
     * @param bank question snapshot to serialize
     * @return CSV representation of the complete bank
     */
    static String toCsv(List<Question> bank) {
        StringBuilder csv = new StringBuilder(CSV_HEADER).append('\n');
        for (Question question : bank) {
            List<String> fields = new ArrayList<>();
            fields.add(String.valueOf(question.getId()));
            fields.add(question.getLevel().name());
            fields.add(question.getText());
            fields.addAll(question.getAnswers());
            fields.add(String.valueOf(question.getCorrectAnswerIndex() + 1));
            for (int index = 0; index < fields.size(); index++) {
                if (index > 0) {
                    csv.append(',');
                }
                csv.append(quote(fields.get(index)));
            }
            csv.append('\n');
        }
        return csv.toString();
    }

    /**
     * Escapes a field for the encrypted question bank's underlying CSV.
     *
     * @param field unescaped CSV field
     * @return field escaped for the question CSV
     */
    private static String quote(String field) {
        if (field.contains(",") || field.contains("\"") || field.contains("\n") || field.contains("\r")) {
            return '"' + field.replace("\"", "\"\"") + '"';
        }
        return field;
    }

    /**
     * Parses records without treating quoted commas or line breaks as delimiters.
     *
     * @param csv decoded question bank text
     * @return decoded rows in their original order
     */
    private static List<List<String>> splitCsv(String csv) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        String text = csv.startsWith("﻿") ? csv.substring(1) : csv;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < text.length() && text.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                row.add(field.toString());
                field.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                row.add(field.toString());
                field.setLength(0);
                rows.add(row);
                row = new ArrayList<>();
            } else {
                field.append(c);
            }
        }
        if (field.length() > 0 || !row.isEmpty()) {
            row.add(field.toString());
            rows.add(row);
        }
        return rows;
    }
}
