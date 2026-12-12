package gpa.calculator.service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** PBKDF2 password hashing with a random salt for every student. */
public final class PasswordHasher {
    public static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    public static final int ITERATIONS = 210_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    public static String hashPassword(char[] password) {
        validatePassword(password);
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return encode(password, salt, ITERATIONS);
    }

    public static boolean matches(String rawPassword, String encodedCredential) {
        if (rawPassword == null || !isValidCredential(encodedCredential)) {
            return false;
        }
        String[] parts = encodedCredential.split("\\$", -1);
        byte[] salt = Base64.getDecoder().decode(parts[2]);
        byte[] expected = Base64.getDecoder().decode(parts[3]);
        char[] password = rawPassword.toCharArray();
        PBEKeySpec spec = null;
        try {
            spec = new PBEKeySpec(password, salt, Integer.parseInt(parts[1]), expected.length * 8);
            byte[] actual = SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
            return MessageDigest.isEqual(expected, actual);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Current JDK does not support " + ALGORITHM, ex);
        } finally {
            if (spec != null) {
                spec.clearPassword();
            }
            java.util.Arrays.fill(password, '\0');
        }
    }

    public static boolean isValidCredential(String encodedCredential) {
        if (encodedCredential == null) {
            return false;
        }
        try {
            String[] parts = encodedCredential.split("\\$", -1);
            if (parts.length != 4 || !parts[0].equals(ALGORITHM)) {
                return false;
            }
            int iterations = Integer.parseInt(parts[1]);
            int saltLength = Base64.getDecoder().decode(parts[2]).length;
            int hashLength = Base64.getDecoder().decode(parts[3]).length;
            return iterations >= 100_000 && iterations <= 1_000_000
                    && saltLength == SALT_BYTES && hashLength == HASH_BITS / 8;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static String encode(char[] password, byte[] salt, int iterations) {
        PBEKeySpec spec = null;
        try {
            spec = new PBEKeySpec(password, salt, iterations, HASH_BITS);
            byte[] hash = SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
            return ALGORITHM + "$" + iterations + "$"
                    + Base64.getEncoder().encodeToString(salt) + "$"
                    + Base64.getEncoder().encodeToString(hash);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Current JDK does not support " + ALGORITHM, ex);
        } finally {
            if (spec != null) {
                spec.clearPassword();
            }
        }
    }

    private static void validatePassword(char[] password) {
        if (password == null || password.length < 8 || password.length > 200) {
            throw new IllegalArgumentException("Password must contain 8–200 characters / 密码长度须为 8–200 个字符");
        }
    }
}
