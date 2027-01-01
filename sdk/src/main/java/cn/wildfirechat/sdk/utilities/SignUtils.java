package cn.wildfirechat.sdk.utilities;

import cn.wildfirechat.common.ServerApiSignUtils;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.http.client.methods.HttpPost;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

/**
 * Server API 请求签名工具。
 *
 * v2（默认开启）：
 *   X-Sign-Version: 2
 *   sign = HMAC-SHA256(secret, method + "\n" + uri + "\n" + timestamp + "\n" + nonce + "\n" + sha256Hex(body))
 *
 * v1（兼容旧服务端，初始化时传 supportV2=false）：
 *   sign = SHA1(nonce + "|" + secret + "|" + timestamp)
 */
public final class SignUtils {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int V1_NONCE_MAX_RANGE = 1000000;
    private static final int V2_NONCE_BYTES = 16;

    private SignUtils() {
    }

    /**
     * 给 HttpPost 设置签名相关请求头。
     *
     * @param httpPost  请求
     * @param secret    Admin/Robot/Channel 密钥
     * @param body      实际发送的请求体（UTF-8 JSON），可为空字符串
     * @param supportV2 是否使用 v2 签名
     */
    public static void addSignHeaders(HttpPost httpPost, String secret, String body, boolean supportV2) {
        long timestamp = System.currentTimeMillis();
        String timestampStr = String.valueOf(timestamp);
        String nonce;
        String sign;

        if (supportV2) {
            // v2 需要防重放，nonce 使用 128-bit 随机数，避免旧 6 位随机数在 10 分钟窗口内碰撞
            nonce = randomNonce();
            byte[] bodyBytes = body == null ? new byte[0] : body.getBytes(StandardCharsets.UTF_8);
            String uri = getRequestUri(httpPost.getURI());
            sign = ServerApiSignUtils.signV2(secret, httpPost.getMethod(), uri, timestampStr, nonce, bodyBytes);
            httpPost.setHeader(ServerApiSignUtils.SIGN_VERSION_HEADER, ServerApiSignUtils.SIGN_VERSION_2);
        } else {
            nonce = String.valueOf(SECURE_RANDOM.nextInt(V1_NONCE_MAX_RANGE) + 1);
            sign = DigestUtils.sha1Hex(nonce + "|" + secret + "|" + timestampStr);
        }

        httpPost.setHeader("nonce", nonce);
        httpPost.setHeader("timestamp", timestampStr);
        httpPost.setHeader("sign", sign);
    }

    private static String randomNonce() {
        byte[] bytes = new byte[V2_NONCE_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return ServerApiSignUtils.sha256Hex(bytes).substring(0, V2_NONCE_BYTES * 2);
    }

    /**
     * 取实际发送到服务端的原始 path+query，与服务端 request.getUri() 对齐。
     */
    private static String getRequestUri(URI uri) {
        String rawPath = uri.getRawPath();
        if (rawPath == null || rawPath.isEmpty()) {
            rawPath = "/";
        }
        String rawQuery = uri.getRawQuery();
        return (rawQuery == null || rawQuery.isEmpty()) ? rawPath : rawPath + "?" + rawQuery;
    }
}
