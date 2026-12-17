
package com.fintrack.fintrack_web;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PasswordUtil {

    private static final int ITERATIONS = 120000;
    private static final int KEY_LENGTH = 256;

    public static byte[] generateSalt() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return salt;
    }

    public static String hashPassword(char[] password, byte[] salt)
            throws Exception {

        KeySpec spec = new PBEKeySpec(
                password, salt, ITERATIONS, KEY_LENGTH
        );

        SecretKeyFactory factory =
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");

        byte[] hash = factory.generateSecret(spec).getEncoded();

        return Base64.getEncoder().encodeToString(hash);
    }

    public static String encodeSalt(byte[] salt) {
        return Base64.getEncoder().encodeToString(salt);
    }

    public static byte[] decodeSalt(String salt) {
        return Base64.getDecoder().decode(salt);
    }

    public static boolean verifyPassword(
            char[] password, String storedHash, String storedSalt)
            throws Exception {

        byte[] salt = decodeSalt(storedSalt);
        String enteredHash = hashPassword(password, salt);

        byte[] expected = Base64.getDecoder().decode(storedHash);
        byte[] actual = Base64.getDecoder().decode(enteredHash);

        return MessageDigest.isEqual(actual, expected);
    }
}
