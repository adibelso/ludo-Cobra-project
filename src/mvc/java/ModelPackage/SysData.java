package ModelPackage;

import java.util.List;

/**
 * Singleton: the only access to questions.enc, history.csv and admin.dat.
 *
 * <p>Owner: TBD &middot; first needed in iteration 3.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class SysData {
    private static SysData instance;
    private List<Question> questions;
    private AdminCredential adminCredential;
    private boolean adminAuthenticated;
    private static final String QUESTIONS_FILE = "questions.enc";
    private static final String HISTORY_FILE = "history.csv";
    private static final String ADMIN_FILE = "admin.dat";

    private SysData() {
        // TODO: implement
    }

    public static SysData getInstance() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<Question> loadQuestions() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<Question> getQuestions() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<String> addQuestion(Question question) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<String> updateQuestion(Question question) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<String> deleteQuestion(int id) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<String> validateQuestionBank() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void saveQuestions() {
        // TODO: implement
    }

    public List<GameRecord> loadHistory() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void appendGameRecord(GameRecord record) {
        // TODO: implement
    }

    public boolean loginAdmin(String password) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void logoutAdmin() {
        // TODO: implement
    }

    public boolean isAdminAuthenticated() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    private AdminCredential loadAdminCredential() {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }

    private void encryptQuestions() {
        // TODO: implement
    }

    private void decryptQuestions() {
        // TODO: implement
    }
}
