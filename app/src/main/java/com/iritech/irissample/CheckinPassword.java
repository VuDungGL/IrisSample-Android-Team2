package com.iritech.irissample;

import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** Versioned PBKDF2-HMAC-SHA256; never log credentials or return them to an editor. */
public final class CheckinPassword {
    private static final String PREFIX = "pbkdf2_sha256$";
    public static final int ITERATIONS = 600_000;
    private static final SecureRandom RANDOM = new SecureRandom();
    private CheckinPassword() {}

    public static boolean isEncoded(String value) {
        // Reserve the family prefix: corrupt/unknown versions must never fall back to plaintext.
        return value != null && value.startsWith("pbkdf2_");
    }

    public static String hash(String password) {
        if (password == null || password.isEmpty()) return ""; // CSV students without password cannot check in.
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] key = derive(password, salt, ITERATIONS);
        try {
            return PREFIX + ITERATIONS + "$" + Base64.encodeToString(salt, Base64.NO_WRAP)
                    + "$" + Base64.encodeToString(key, Base64.NO_WRAP);
        } finally { Arrays.fill(key, (byte) 0); }
    }

    public static boolean verify(String password, String stored) {
        if (password == null || password.isEmpty() || stored == null || stored.isEmpty()) return false;
        if (!isEncoded(stored)) return MessageDigest.isEqual(
                password.getBytes(StandardCharsets.UTF_8), stored.getBytes(StandardCharsets.UTF_8));
        try {
            String[] parts = stored.split("\\$", -1);
            if (parts.length != 4 || !"pbkdf2_sha256".equals(parts[0])) return false;
            int rounds = Integer.parseInt(parts[1]);
            if (rounds < 1 || rounds > 2_000_000 || parts[2].length() > 64 || parts[3].length() > 64) return false;
            byte[] salt = Base64.decode(parts[2], Base64.NO_WRAP);
            byte[] expected = Base64.decode(parts[3], Base64.NO_WRAP);
            if (salt.length != 16 || expected.length != 32) return false;
            byte[] actual = derive(password, salt, rounds);
            try { return MessageDigest.isEqual(expected, actual); }
            finally { Arrays.fill(actual, (byte) 0); }
        } catch (IllegalArgumentException malformed) { return false; }
    }

    private static byte[] derive(String password, byte[] salt, int rounds) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, rounds, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (java.security.NoSuchAlgorithmException unavailableOnApi23To25) {
            return deriveWithMac(password, salt, rounds);
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException("Không thể bảo vệ mật khẩu điểm danh", failure);
        } finally { spec.clearPassword(); }
    }

    /** RFC 8018 single 32-byte block; HmacSHA256 is available on minSdk 23. */
    static byte[] deriveWithMac(String password, byte[] salt, int rounds) {
        byte[] bytes = password.getBytes(StandardCharsets.UTF_8);
        byte[] u = null;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(bytes, "HmacSHA256"));
            mac.update(salt);
            u = mac.doFinal(new byte[]{0, 0, 0, 1});
            byte[] key = u.clone();
            for (int i = 1; i < rounds; i++) {
                byte[] next = mac.doFinal(u);
                Arrays.fill(u, (byte) 0);
                u = next;
                for (int j = 0; j < key.length; j++) key[j] ^= u[j];
            }
            return key;
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException("Không thể bảo vệ mật khẩu điểm danh", failure);
        } finally {
            Arrays.fill(bytes, (byte) 0);
            if (u != null) Arrays.fill(u, (byte) 0);
        }
    }

    /** A loaded entity may retain its current hash; all new input is treated as a password. */
    public static String forSave(String input, String old) {
        if (input == null || input.isEmpty() || (isEncoded(old) && old.equals(input)))
            return old == null || old.isEmpty() ? "" : isEncoded(old) ? old : hash(old);
        return hash(input);
    }
}
