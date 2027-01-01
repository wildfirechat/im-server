package cn.wildfirechat.common;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/**
 * Server API（Admin / Robot / Channel）v2 签名算法，服务端与 SDK 共用，避免两端实现不一致。
 *
 * canonical = method + "\n" + uri + "\n" + timestamp + "\n" + nonce + "\n" + sha256Hex(body)
 * sign = lowercaseHex(HMAC-SHA256(secret, canonical))
 */
public final class ServerApiSignUtils {
    public static final String SIGN_VERSION_HEADER = "X-Sign-Version";
    public static final String SIGN_VERSION_1 = "1";
    public static final String SIGN_VERSION_2 = "2";

    private static final char[] HEX_DIGITS = "0123456789abcdef".toCharArray();

    private ServerApiSignUtils() {
    }

    public static String canonicalV2(String method, String uri, String timestamp, String nonce, byte[] body) {
        String normalizedMethod = method == null ? "" : method.toUpperCase(Locale.ROOT);
        String normalizedUri = uri == null ? "" : uri;
        return normalizedMethod + "\n" + normalizedUri + "\n" + timestamp + "\n" + nonce + "\n" + sha256Hex(body);
    }

    public static String signV2(String secret, String method, String uri, String timestamp, String nonce, byte[] body) {
        return hmacSha256Hex(secret, canonicalV2(method, uri, timestamp, nonce, body));
    }

    public static String sha256Hex(byte[] body) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return toHex(digest.digest(body == null ? new byte[0] : body));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    public static String hmacSha256Hex(String secret, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return toHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("HmacSHA256 failure", e);
        }
    }

    private static String toHex(byte[] bytes) {
        char[] chars = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int value = bytes[i] & 0xFF;
            chars[i * 2] = HEX_DIGITS[value >>> 4];
            chars[i * 2 + 1] = HEX_DIGITS[value & 0x0F];
        }
        return new String(chars);
    }
}
