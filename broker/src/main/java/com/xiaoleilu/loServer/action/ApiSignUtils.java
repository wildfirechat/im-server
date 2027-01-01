/*
 * This file is part of the Wildfire Chat package.
 * (c) Heavyrain2012 <heavyrain.lee@gmail.com>
 *
 * For the full copyright and license information, please view the LICENSE
 * file that was distributed with this source code.
 */

package com.xiaoleilu.loServer.action;

import cn.hutool.cache.CacheUtil;
import cn.hutool.cache.impl.LRUCache;
import cn.wildfirechat.common.ErrorCode;
import cn.wildfirechat.common.ServerApiSignUtils;
import com.xiaoleilu.loServer.handler.Request;
import org.apache.commons.codec.digest.DigestUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.Map;

/**
 * Server API（Admin / Robot / Channel）签名校验。
 *
 * v1（兼容旧调用方，不传 X-Sign-Version 或 X-Sign-Version: 1）：
 *   sign = SHA1(nonce + "|" + secret + "|" + timestamp)
 *
 * v2（请求头 X-Sign-Version: 2）：
 *   sign = HMAC-SHA256(secret, canonical)
 *   canonical = method + "\n" + uri + "\n" + timestamp + "\n" + nonce + "\n" + sha256Hex(body)
 *   - method：HTTP 方法，统一大写，如 POST
 *   - uri：HTTP 请求行中的 path+query（不含 scheme 和 host），即服务端 request.getUri()
 *   - timestamp：毫秒时间戳，允许 ±5 分钟
 *   - nonce：单次请求随机串，长度不超过 128，同一 caller 在 10 分钟内不可重复
 *   - body：原始请求体字节，无请求体时为空字节
 *   - sign：小写十六进制字符串
 *
 * 防重放使用进程内 Hutool LRUCache（带 TTL 和容量上限），多节点部署时每个节点各自校验，
 * 跨节点重放窗口仍受 v2 时间窗限制。
 */
public final class ApiSignUtils {
    private static final Logger LOG = LoggerFactory.getLogger(ApiSignUtils.class);

    public static final String SIGN_VERSION_HEADER = ServerApiSignUtils.SIGN_VERSION_HEADER;
    public static final String SIGN_VERSION_1 = ServerApiSignUtils.SIGN_VERSION_1;
    public static final String SIGN_VERSION_2 = ServerApiSignUtils.SIGN_VERSION_2;

    /** v1 兼容时间窗，保持原有 2 小时 */
    public static final long V1_TIME_WINDOW_MS = 2 * 60 * 60 * 1000L;
    /** v2 时间窗 ±5 分钟 */
    public static final long V2_TIME_WINDOW_MS = 5 * 60 * 1000L;

    private static final int MAX_NONCE_LENGTH = 128;
    private static final int V2_SIGN_LENGTH = 64;
    /** 防重放缓存 TTL 必须大于 v2 时间窗 */
    private static final long NONCE_CACHE_EXPIRE_MS = 10 * 60 * 1000L;
    private static final int NONCE_CACHE_MAX_SIZE = 200_000;

    private static final LRUCache<String, Boolean> NONCE_CACHE = CacheUtil.newLRUCache(NONCE_CACHE_MAX_SIZE, NONCE_CACHE_EXPIRE_MS);

    private ApiSignUtils() {
    }

    /**
     * 读取签名版本，未传时返回空串（按 v1 处理）。
     */
    public static String getSignVersion(Request request) {
        String version = getHeaderIgnoreCase(request, SIGN_VERSION_HEADER);
        return version == null ? "" : version.trim();
    }

    public static boolean isSupportedVersion(String version) {
        return version == null || version.isEmpty()
            || SIGN_VERSION_1.equals(version) || SIGN_VERSION_2.equals(version);
    }

    public static boolean isV2(String version) {
        return SIGN_VERSION_2.equals(version);
    }

    /**
     * 校验时间戳是否在允许窗口内。
     */
    public static ErrorCode checkTimeWindow(long timestamp, boolean v2) {
        long window = v2 ? V2_TIME_WINDOW_MS : V1_TIME_WINDOW_MS;
        if (Math.abs(System.currentTimeMillis() - timestamp) > window) {
            return ErrorCode.ERROR_CODE_SIGN_EXPIRED;
        }
        return ErrorCode.ERROR_CODE_SUCCESS;
    }

    /**
     * v1 签名校验，保持旧调用方兼容。
     */
    public static ErrorCode verifyV1(String nonce, String secret, String timestamp, String sign) {
        if (secret == null || sign == null) {
            return ErrorCode.ERROR_CODE_AUTH_FAILURE;
        }
        String expected = DigestUtils.sha1Hex(nonce + "|" + secret + "|" + timestamp);
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), sign.getBytes(StandardCharsets.UTF_8))
            ? ErrorCode.ERROR_CODE_SUCCESS : ErrorCode.ERROR_CODE_AUTH_FAILURE;
    }

    /**
     * v2 签名校验：时间窗 + HMAC-SHA256 + 本地 nonce 防重放。
     *
     * @param request  请求
     * @param secret   对应 Admin/Robot/Channel 的密钥
     * @param scope    调用方类型：admin/robot/channel
     * @param callerId Robot 取 rid，Channel 取 cid，Admin 传空串
     */
    public static ErrorCode verifyV2(Request request, String secret, String scope, String callerId,
                                     String nonce, String timestamp, long ts, String sign) {
        if (secret == null || sign == null || nonce == null) {
            return ErrorCode.ERROR_CODE_AUTH_FAILURE;
        }
        if (nonce.length() > MAX_NONCE_LENGTH || sign.length() != V2_SIGN_LENGTH) {
            return ErrorCode.ERROR_CODE_API_NOT_SIGNED;
        }
        if (checkTimeWindow(ts, true) != ErrorCode.ERROR_CODE_SUCCESS) {
            return ErrorCode.ERROR_CODE_SIGN_EXPIRED;
        }

        String expected = signV2(secret, request.getMethod(), request.getUri(), timestamp, nonce, request.getBodyBytes());
        byte[] expectedBytes = expected.getBytes(StandardCharsets.UTF_8);
        byte[] signBytes = sign.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expectedBytes, signBytes)) {
            return ErrorCode.ERROR_CODE_AUTH_FAILURE;
        }

        String replayKey = scope + "|" + (callerId == null ? "" : callerId) + "|" + nonce;
        synchronized (NONCE_CACHE) {
            if (NONCE_CACHE.containsKey(replayKey)) {
                LOG.warn("Server api sign replay detected, scope={}, caller={}", scope, callerId);
                return ErrorCode.ERROR_CODE_AUTH_FAILURE;
            }
            NONCE_CACHE.put(replayKey, Boolean.TRUE);
        }
        return ErrorCode.ERROR_CODE_SUCCESS;
    }

    /**
     * 计算 v2 签名，供服务端校验及调用方实现参考。
     */
    public static String signV2(String secret, String method, String uri, String timestamp, String nonce, byte[] body) {
        return ServerApiSignUtils.signV2(secret, method, uri, timestamp, nonce, body);
    }

    public static String canonicalV2(String method, String uri, String timestamp, String nonce, byte[] body) {
        return ServerApiSignUtils.canonicalV2(method, uri, timestamp, nonce, body);
    }

    public static String sha256Hex(byte[] body) {
        return ServerApiSignUtils.sha256Hex(body);
    }

    public static String hmacSha256Hex(String secret, String data) {
        return ServerApiSignUtils.hmacSha256Hex(secret, data);
    }

    private static String getHeaderIgnoreCase(Request request, String name) {
        String value = request.getHeader(name);
        if (value != null) {
            return value;
        }
        Map<String, String> headers = request.getHeaders();
        if (headers != null) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(name)) {
                    return entry.getValue();
                }
            }
        }
        return null;
    }
}
