package fun.enoughvisuals.systems.security;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.Base64;

/** AES-256-GCM encryption. Key from ENOUGH_AES_KEY env var. */
public final class Crypto {
    private static final String ALG = "AES/GCM/NoPadding";
    private static final int GCM_IV_LEN = 12;
    private static final int GCM_TAG_LEN = 128;
    private static final SecureRandom RNG = new SecureRandom();

    private Crypto() {}

    private static SecretKey key() {
        String b64 = System.getenv("ENOUGH_AES_KEY");
        if (b64 == null || b64.isBlank()) {
            try {
                java.util.Properties p = new java.util.Properties();
                java.io.File f = new java.io.File("run/enoughvisuals-dev.properties");
                if (f.exists()) {
                    try (java.io.FileInputStream in = new java.io.FileInputStream(f)) {
                        p.load(in);
                        b64 = p.getProperty("enough.aes.key");
                    }
                }
            } catch (Exception ignored) {}
        }
        if (b64 == null || b64.isBlank()) return null;
        byte[] raw = Base64.getDecoder().decode(b64.trim());
        if (raw.length != 32) return null;
        return new SecretKeySpec(raw, "AES");
    }

    public static String encrypt(String plain) {
        if (plain == null || plain.isEmpty()) return plain;
        SecretKey k = key();
        if (k == null) return plain;
        try {
            byte[] iv = new byte[GCM_IV_LEN];
            RNG.nextBytes(iv);
            Cipher c = Cipher.getInstance(ALG);
            c.init(Cipher.ENCRYPT_MODE, k, new GCMParameterSpec(GCM_TAG_LEN, iv));
            byte[] ct = c.doFinal(plain.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            ByteBuffer bb = ByteBuffer.allocate(iv.length + ct.length);
            bb.put(iv);
            bb.put(ct);
            return Base64.getEncoder().encodeToString(bb.array());
        } catch (Exception e) {
            return plain;
        }
    }

    public static String decrypt(String enc) {
        if (enc == null || enc.isEmpty()) return enc;
        SecretKey k = key();
        if (k == null) return enc;
        try {
            byte[] all = Base64.getDecoder().decode(enc);
            if (all.length < GCM_IV_LEN + 16) return enc;
            byte[] iv = new byte[GCM_IV_LEN];
            System.arraycopy(all, 0, iv, 0, GCM_IV_LEN);
            byte[] ct = new byte[all.length - GCM_IV_LEN];
            System.arraycopy(all, GCM_IV_LEN, ct, 0, ct.length);
            Cipher c = Cipher.getInstance(ALG);
            c.init(Cipher.DECRYPT_MODE, k, new GCMParameterSpec(GCM_TAG_LEN, iv));
            return new String(c.doFinal(ct), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            return enc;
        }
    }
}
