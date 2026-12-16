package com.usk.login;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hash de senha com PBKDF2-HMAC-SHA256 e sal aleatório.
 * Formato guardado: pbkdf2$<iterações>$<sal base64>$<hash base64>.
 * Senhas do UskLogin 1.x (texto puro) ainda são aceitas e devem ser regravadas com hash após o login.
 */
final class PasswordHasher {
  private static final String PREFIX = "pbkdf2$";
  private static final int ITERATIONS = 210_000;
  private static final int SALT_BYTES = 16;
  private static final int HASH_BITS = 256;
  private static final SecureRandom RANDOM = new SecureRandom();

  private PasswordHasher() {}

  static String hash(String password) {
    byte[] salt = new byte[SALT_BYTES];
    RANDOM.nextBytes(salt);
    byte[] hash = pbkdf2(password, salt, ITERATIONS);
    Base64.Encoder b64 = Base64.getEncoder();
    return PREFIX + ITERATIONS + "$" + b64.encodeToString(salt) + "$" + b64.encodeToString(hash);
  }

  static boolean verify(String password, String stored) {
    if (stored == null || stored.isEmpty()) return false;
    if (!isHashed(stored)) {
      // Conta antiga (UskLogin 1.x guardava a senha em texto puro).
      return MessageDigest.isEqual(
          password.getBytes(StandardCharsets.UTF_8), stored.getBytes(StandardCharsets.UTF_8));
    }
    String[] parts = stored.split("\\$");
    if (parts.length != 4) return false;
    try {
      int iterations = Integer.parseInt(parts[1]);
      byte[] salt = Base64.getDecoder().decode(parts[2]);
      byte[] expected = Base64.getDecoder().decode(parts[3]);
      return MessageDigest.isEqual(expected, pbkdf2(password, salt, iterations));
    } catch (IllegalArgumentException e) {
      return false;
    }
  }

  static boolean isHashed(String stored) {
    return stored != null && stored.startsWith(PREFIX);
  }

  /** True se o hash usa menos iterações que o padrão atual (ou é texto puro) e deve ser refeito. */
  static boolean needsRehash(String stored) {
    if (!isHashed(stored)) return true;
    String[] parts = stored.split("\\$");
    try {
      return parts.length != 4 || Integer.parseInt(parts[1]) < ITERATIONS;
    } catch (NumberFormatException e) {
      return true;
    }
  }

  private static byte[] pbkdf2(String password, byte[] salt, int iterations) {
    PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, HASH_BITS);
    try {
      return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
    } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
      throw new IllegalStateException("PBKDF2 indisponível nesta JVM", e);
    } finally {
      spec.clearPassword();
    }
  }
}
