package ModelPackage;

/**
 * Salted password hash of the administrator.
 *
 * <p>Owner: TBD &middot; first needed in iteration 3.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class AdminCredential {
    private byte[] salt;
    private byte[] passwordHash;

    public boolean verifyPassword(String password) {
        // TODO: implement
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
