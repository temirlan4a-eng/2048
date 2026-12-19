package org.example.game2048javafx;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class PasswordHasher {
  private static final int ITERATIONS = 120_000;
  private static final int KEY_LENGTH = 256;
  private static final int SALT_LENGTH = 16;
  private static final SecureRandom RANDOM = new SecureRandom();

  private PasswordHasher() {}

  static PasswordHash hash(String password) {
    byte[] salt = new byte[SALT_LENGTH];
    RANDOM.nextBytes(salt);
    return new PasswordHash(
        Base64.getEncoder().encodeToString(salt),
        Base64.getEncoder().encodeToString(derive(password, salt)));
  }

  static boolean matches(String password, String encodedSalt, String encodedHash) {
    byte[] salt = Base64.getDecoder().decode(encodedSalt);
    byte[] expectedHash = Base64.getDecoder().decode(encodedHash);
    return MessageDigest.isEqual(expectedHash, derive(password, salt));
  }

  private static byte[] derive(String password, byte[] salt) {
    char[] passwordChars = password.toCharArray();
    PBEKeySpec keySpec = new PBEKeySpec(passwordChars, salt, ITERATIONS, KEY_LENGTH);
    try {
      return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
          .generateSecret(keySpec)
          .getEncoded();
    } catch (java.security.GeneralSecurityException exception) {
      throw new IllegalStateException("Unable to hash the password.", exception);
    } finally {
      keySpec.clearPassword();
      java.util.Arrays.fill(passwordChars, '\0');
    }
  }

  record PasswordHash(String salt, String hash) {}
}
