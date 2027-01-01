package com.xiaoleilu.loServer.action;

import cn.wildfirechat.common.ErrorCode;
import org.junit.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * Server API v2 签名算法固定向量与基础校验，保证服务端与调用方实现一致。
 */
public class ApiSignUtilsTest {

    private static final String SECRET = "test-secret";
    private static final String METHOD = "POST";
    private static final String URI = "/admin/user/create?x=1";
    private static final String TIMESTAMP = "1700000000000";
    private static final String NONCE = "abc123";
    private static final String BODY = "{\"a\":1,\"b\":\"中文\"}";

    @Test
    public void v2SignMatchesKnownVector() {
        byte[] body = BODY.getBytes(StandardCharsets.UTF_8);
        assertEquals("db1e1d174330db0f00974178407b16d090326f28edd3798338fe91c275dc5466", ApiSignUtils.sha256Hex(body));
        assertEquals(
            "POST\n/admin/user/create?x=1\n1700000000000\nabc123\ndb1e1d174330db0f00974178407b16d090326f28edd3798338fe91c275dc5466",
            ApiSignUtils.canonicalV2(METHOD, URI, TIMESTAMP, NONCE, body));
        assertEquals(
            "65abeeb0bf53171c40a29fd92cd7dfc13ce3f4ddb2939c78fec3a7ab112fdaf4",
            ApiSignUtils.signV2(SECRET, METHOD, URI, TIMESTAMP, NONCE, body));
    }

    @Test
    public void v2SignBindsEveryPart() {
        byte[] body = BODY.getBytes(StandardCharsets.UTF_8);
        String base = ApiSignUtils.signV2(SECRET, METHOD, URI, TIMESTAMP, NONCE, body);
        assertNotEquals(base, ApiSignUtils.signV2(SECRET, "GET", URI, TIMESTAMP, NONCE, body));
        assertNotEquals(base, ApiSignUtils.signV2(SECRET, METHOD, "/admin/user/delete", TIMESTAMP, NONCE, body));
        assertNotEquals(base, ApiSignUtils.signV2(SECRET, METHOD, URI, "1700000000001", NONCE, body));
        assertNotEquals(base, ApiSignUtils.signV2(SECRET, METHOD, URI, TIMESTAMP, "abc124", body));
        assertNotEquals(base, ApiSignUtils.signV2(SECRET, METHOD, URI, TIMESTAMP, NONCE, "{}".getBytes(StandardCharsets.UTF_8)));
        assertEquals(base, ApiSignUtils.signV2(SECRET, "post", URI, TIMESTAMP, NONCE, body));
    }

    @Test
    public void v1SignStillWorks() {
        String sign = "05ef39a70d18dedf9eb38fa37765685f16e0adbc";
        assertEquals(ErrorCode.ERROR_CODE_SUCCESS, ApiSignUtils.verifyV1(NONCE, SECRET, TIMESTAMP, sign));
        assertEquals(ErrorCode.ERROR_CODE_AUTH_FAILURE, ApiSignUtils.verifyV1(NONCE, SECRET, TIMESTAMP, "0000000000000000000000000000000000000000"));
        assertEquals(ErrorCode.ERROR_CODE_AUTH_FAILURE, ApiSignUtils.verifyV1("other", SECRET, TIMESTAMP, sign));
    }

    @Test
    public void versionAndTimeWindow() {
        assertTrue(ApiSignUtils.isSupportedVersion(""));
        assertTrue(ApiSignUtils.isSupportedVersion("1"));
        assertTrue(ApiSignUtils.isSupportedVersion("2"));
        assertFalse(ApiSignUtils.isSupportedVersion("3"));

        long now = System.currentTimeMillis();
        assertEquals(ErrorCode.ERROR_CODE_SUCCESS, ApiSignUtils.checkTimeWindow(now, true));
        assertEquals(ErrorCode.ERROR_CODE_SIGN_EXPIRED, ApiSignUtils.checkTimeWindow(now - 6 * 60 * 1000L, true));
        assertEquals(ErrorCode.ERROR_CODE_SIGN_EXPIRED, ApiSignUtils.checkTimeWindow(now + 6 * 60 * 1000L, true));
        assertEquals(ErrorCode.ERROR_CODE_SUCCESS, ApiSignUtils.checkTimeWindow(now - 4 * 60 * 1000L, false));
        assertEquals(ErrorCode.ERROR_CODE_SIGN_EXPIRED, ApiSignUtils.checkTimeWindow(now - 3 * 60 * 60 * 1000L, false));
    }
}
