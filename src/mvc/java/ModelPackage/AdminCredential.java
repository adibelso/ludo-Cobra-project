package ModelPackage;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/**
 * Salted password hash of the administrator.
 * SRS: FR-ADM-01 (one predefined account), FR-ADM-03 (salted hash, never plain text),
 * FR-SI-04 (stored in admin.dat).
 *
 * <p>The hash is PBKDF2 with HMAC-SHA256. In {@code admin.dat} the credential is one line:
 * the salt and the hash in Base64, separated by a colon.</p>
 *
 * <p>Owner: Roni &middot; first needed in iteration 3.
 * Generated from the class diagram (docs/ClassDiagram_COBRA.drawio); keep both in sync.</p>
 */
public class AdminCredential {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 65_536;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;

    private final byte[] salt;
    private final byte[] passwordHash;

    /**
     * Copies a stored salt and derived hash into an immutable credential.
     *
     * @param salt         the random salt used for the hash
     * @param passwordHash the PBKDF2 hash of the password with this salt
     * @throws IllegalArgumentException if the salt or the hash is missing or empty
     */
    public AdminCredential(byte[] salt, byte[] passwordHash) {
        if (salt == null || salt.length == 0 || passwordHash == null || passwordHash.length == 0) {
            throw new IllegalArgumentException("The salt and the password hash are required");
        }
        this.salt = salt.clone();
        this.passwordHash = passwordHash.clone();
    }

    /**
     * Creates the credential for a new password with a new random salt. Used to prepare
     * {@code admin.dat}; the password itself is never stored.
     *
     * @param password the administrator password
     * @return the credential that accepts exactly this password
     * @throws IllegalArgumentException if the password is null or empty
     */
    public static AdminCredential create(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("The password must not be empty");
        }
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        return new AdminCredential(salt, hash(password, salt));
    }

    /**
     * FR-ADM-02: checks a password entered at login. The hashes are compared in constant time.
     *
     * @param password the entered password
     * @return true only if it is the administrator password; false for null or empty input
     */
    public boolean verifyPassword(String password) {
        if (password == null || password.isEmpty()) {
            return false;
        }
        return MessageDigest.isEqual(passwordHash, hash(password, salt));
    }

    /** {@return the line stored in {@code admin.dat}: Base64 salt, a colon, Base64 hash} */
    public String toFileText() {
        Base64.Encoder encoder = Base64.getEncoder();
        return encoder.encodeToString(salt) + ":" + encoder.encodeToString(passwordHash);
    }

    /**
     * Reads the line stored in {@code admin.dat}. Surrounding spaces and line breaks are ignored.
     *
     * @param text the file content
     * @return the stored credential
     * @throws IllegalArgumentException if the text is not a salt and a hash in Base64
     */
    public static AdminCredential fromFileText(String text) {
        if (text == null) {
            throw new IllegalArgumentException("The administrator file is empty");
        }
        String[] parts = text.strip().split(":", -1);
        if (parts.length != 2) {
            throw new IllegalArgumentException("The administrator file does not contain a salt and a hash");
        }
        Base64.Decoder decoder = Base64.getDecoder();
        return new AdminCredential(decoder.decode(parts[0]), decoder.decode(parts[1]));
    }

    /** {@return the salt length in bytes (for tests)} */
    int getSaltLength() {
        return salt.length;
    }

    /** {@return the hash length in bytes (for tests)} */
    int getHashLength() {
        return passwordHash.length;
    }

    /**
     * Derives the stored credential using the supplied salt.
     *
     * @param password candidate administrator password
     * @param salt random bytes associated with this credential
     * @return derived password hash bytes
     */
    private static byte[] hash(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, HASH_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(ALGORITHM + " is not available", e);
        } finally {
            spec.clearPassword();
        }
    }

    /** {@return safe description without the stored credential values} */
    @Override
    public String toString() {
        // Never print the salt or the hash, e.g. in a log.
        return "AdminCredential[salt=" + salt.length + " bytes, hash=" + passwordHash.length + " bytes]";
    }

    /**
     * Compares the salt and password hash of two credentials.
     *
     * @param other object to compare with this credential
     * @return true for an equivalent credential
     */
    @Override
    public boolean equals(Object other) {
        return other instanceof AdminCredential credential
                && Arrays.equals(salt, credential.salt)
                && Arrays.equals(passwordHash, credential.passwordHash);
    }

    /** {@return hash code consistent with credential equality} */
    @Override
    public int hashCode() {
        return 31 * Arrays.hashCode(salt) + Arrays.hashCode(passwordHash);
    }
}
