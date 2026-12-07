package bigherosix.pasalubong.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class PasswordUtil {

    // Returns the SHA-256 hash of a password as 64 lowercase hex characters (the passwordhash column)
    public static String hash(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            // Every Java runtime is required to support SHA-256, so this cannot happen
            throw new IllegalStateException("SHA-256 is not available.", e);
        }
    }
}
