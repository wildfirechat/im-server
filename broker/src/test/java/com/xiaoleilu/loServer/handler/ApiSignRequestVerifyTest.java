package com.xiaoleilu.loServer.handler;

import cn.wildfirechat.common.ErrorCode;
import cn.wildfirechat.common.ServerApiSignUtils;
import com.xiaoleilu.loServer.action.ApiSignUtils;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.handler.codec.http.DefaultFullHttpRequest;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.handler.codec.http.HttpVersion;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 通过真实 Request 对象验证 v2 签名校验：body/URI/method 绑定、防重放、时间窗和版本头。
 */
public class ApiSignRequestVerifyTest {
    private static final String SECRET = "test-secret";
    private static final String NONCE = "n-" + UUID.randomUUID();
    private static final String BODY = "{\"userId\":\"u1\",\"name\":\"中文\"}";
    private static final String URI = "/admin/user/create?x=1";

    private static Request buildRequest(String uri, String body, String nonce, long ts, String sign, String version) {
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelInboundHandlerAdapter());
        ChannelHandlerContext ctx = channel.pipeline().firstContext();
        FullHttpRequest fullHttpRequest = new DefaultFullHttpRequest(HttpVersion.HTTP_1_1, HttpMethod.POST, uri,
            Unpooled.copiedBuffer(body, StandardCharsets.UTF_8));
        // 免费版 Request.putIp 会强转 channel.remoteAddress 为 InetSocketAddress，测试里用 X-Forwarded-For 走 IP 解析分支
        fullHttpRequest.headers().set("X-Forwarded-For", "127.0.0.1");
        fullHttpRequest.headers().set("nonce", nonce);
        fullHttpRequest.headers().set("timestamp", String.valueOf(ts));
        fullHttpRequest.headers().set("sign", sign);
        if (version != null) {
            fullHttpRequest.headers().set("X-Sign-Version", version);
        }
        return Request.build(ctx, fullHttpRequest);
    }

    private static String sign(String uri, String body, String nonce, long ts) {
        return ServerApiSignUtils.signV2(SECRET, "POST", uri, String.valueOf(ts), nonce, body.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void v2RequestVerifiesAndQueryIsBound() {
        long ts = System.currentTimeMillis();
        String nonce = NONCE + "-1";
        Request request = buildRequest(URI, BODY, nonce, ts, sign(URI, BODY, nonce, ts), "2");
        assertEquals("2", ApiSignUtils.getSignVersion(request));
        assertEquals(ErrorCode.ERROR_CODE_SUCCESS,
            ApiSignUtils.verifyV2(request, SECRET, "admin", "", nonce, String.valueOf(ts), ts, request.getHeader("sign")));

        // 只改 query 也必须验签失败
        String nonce2 = NONCE + "-2";
        String signForOldQuery = sign(URI, BODY, nonce2, ts);
        Request tamperedQuery = buildRequest("/admin/user/create?x=2", BODY, nonce2, ts, signForOldQuery, "2");
        assertEquals(ErrorCode.ERROR_CODE_AUTH_FAILURE,
            ApiSignUtils.verifyV2(tamperedQuery, SECRET, "admin", "", nonce2, String.valueOf(ts), ts, signForOldQuery));
    }

    @Test
    public void v2RequestBodyIsBound() {
        long ts = System.currentTimeMillis();
        String nonce = NONCE + "-3";
        String oldSign = sign(URI, BODY, nonce, ts);
        Request tampered = buildRequest(URI, "{\"userId\":\"u2\"}", nonce, ts, oldSign, "2");
        assertEquals(ErrorCode.ERROR_CODE_AUTH_FAILURE,
            ApiSignUtils.verifyV2(tampered, SECRET, "admin", "", nonce, String.valueOf(ts), ts, oldSign));
    }

    @Test
    public void v2NonceReplayIsRejected() {
        long ts = System.currentTimeMillis();
        String nonce = NONCE + "-4";
        String sign = sign(URI, BODY, nonce, ts);
        Request request = buildRequest(URI, BODY, nonce, ts, sign, "2");
        assertEquals(ErrorCode.ERROR_CODE_SUCCESS,
            ApiSignUtils.verifyV2(request, SECRET, "admin", "", nonce, String.valueOf(ts), ts, sign));
        assertEquals(ErrorCode.ERROR_CODE_AUTH_FAILURE,
            ApiSignUtils.verifyV2(request, SECRET, "admin", "", nonce, String.valueOf(ts), ts, sign));
    }

    @Test
    public void v2ExpiredTimestampIsRejected() {
        long ts = System.currentTimeMillis() - 6 * 60 * 1000L;
        String nonce = NONCE + "-5";
        String sign = sign(URI, BODY, nonce, ts);
        Request request = buildRequest(URI, BODY, nonce, ts, sign, "2");
        assertEquals(ErrorCode.ERROR_CODE_SIGN_EXPIRED,
            ApiSignUtils.verifyV2(request, SECRET, "admin", "", nonce, String.valueOf(ts), ts, sign));
    }

    @Test
    public void versionHeaderIsCaseInsensitiveAndValidated() {
        long ts = System.currentTimeMillis();
        String nonce = NONCE + "-6";
        Request lowerCaseHeader = buildRequest(URI, BODY, nonce, ts, sign(URI, BODY, nonce, ts), null);
        lowerCaseHeader.getHeaders().put("x-sign-version", "2");
        assertEquals("2", ApiSignUtils.getSignVersion(lowerCaseHeader));

        Request unsupported = buildRequest(URI, BODY, nonce, ts, sign(URI, BODY, nonce, ts), "3");
        assertEquals("3", ApiSignUtils.getSignVersion(unsupported));
        assertFalse(ApiSignUtils.isSupportedVersion("3"));
        assertTrue(ApiSignUtils.isSupportedVersion(""));
        assertTrue(ApiSignUtils.isSupportedVersion("1"));
        assertTrue(ApiSignUtils.isSupportedVersion("2"));
    }
}
