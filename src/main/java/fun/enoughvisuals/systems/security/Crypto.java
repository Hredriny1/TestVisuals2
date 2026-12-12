package fun.enoughvisuals.systems.security;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.Base64;

/** AES-256-GCM. Key from ENOUGH_AES_KEY env var. Mandatory. */
public final class Crypto {
    private static final String ALG = "AES/GCM/NoPadding";
    private static final int GCM_IV_LEN = 12;
    private static final int GCM_TAG_LEN = 128;
    private static final SecureRandom RNG = new SecureRandom();

    private Crypto() {}

    private static SecretKey key() {
        String b64 = System.getenv("ENOUGH_AES_KEY");
        if (b64 == null || b64.isBlank()) {
            throw new IllegalStateException("ENOUGH_AES_KEY not set");
        }
        byte[] raw = Base64.getDecoder().decode(b64.trim());
        if (raw.length != 32) throw new IllegalStateException("ENOUGH_AES_KEY must be 32 bytes");
        return new SecretKeySpec(raw, "AES");
    }

    public static String encrypt(String plain) {
        if (plain == null || plain.isEmpty()) return plain;
        try {
            byte[] iv = new byte[GCM_IV_LEN];
            RNG.nextBytes(iv);
            Cipher c = Cipher.getInstance(ALG);
            c.init(Cipher.ENCRYPT_MODE, key(), new GCMParameterSpec(GCM_TAG_LEN, iv));
            byte[] ct = c.doFinal(plain.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            ByteBuffer bb = ByteBuffer.allocate(iv.length + ct.length);
            bb.put(iv);
            bb.put(ct);
            return Base64.getEncoder().encodeToString(bb.array());
        } catch (Exception e) {
            throw new RuntimeException("Encryption failed", e);
        }
    }

    public static String decrypt(String enc) {
        if (enc == null || enc.isEmpty()) return enc;
        try {
            byte[] all = Base64.getDecoder().decode(enc);
            if (all.length < GCM_IV_LEN + 16) throw new IllegalArgumentException("bad ciphertext");
            byte[] iv = new byte[GCM_IV_LEN];
            System.arraycopy(all, 0, iv, 0, GCM_IV_LEN);
            byte[] ct = new byte[all.length - GCM_IV_LEN];
            System.arraycopy(all, GCM_IV_LEN, ct, 0, ct.length);
            Cipher c = Cipher.getInstance(ALG);
            c.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(GCM_TAG_LEN, iv));
            return new String(c.doFinal(ct), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("Decryption failed", e);
        }
    }
}
