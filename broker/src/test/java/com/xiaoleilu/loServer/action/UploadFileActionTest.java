package com.xiaoleilu.loServer.action;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

public class UploadFileActionTest {

    @Test
    public void tokenCarriesSignedFilename() throws Exception {
        String key = "alice-1-1700000000-photo.jpg";
        String token = UploadFileAction.getToken(4, key);
        String[] fileNames = new String[1];
        assertEquals(4, UploadFileAction.validateToken(token, fileNames));
        assertEquals(key, fileNames[0]);
    }

    @Test
    public void acceptsTokenWithoutSignedFilename() throws Exception {
        String token = UploadFileAction.getToken(4, "");
        String[] fileNames = new String[1];
        assertEquals(4, UploadFileAction.validateToken(token, fileNames));
        assertEquals(null, fileNames[0]);
    }

    @Test
    public void rejectsTamperedTokenSignature() {
        String token = UploadFileAction.getToken(4, "alice-1-1700000000-photo.jpg");
        int dot = token.indexOf('.');
        String tampered = token.substring(0, dot + 1) + (token.endsWith("A") ? "B" : "A");
        try {
            UploadFileAction.validateToken(tampered, new String[1]);
            fail("tampered token should be rejected");
        } catch (UploadFileAction.InvalidateTokenExecption expected) {
            // expected
        } catch (Exception e) {
            fail("unexpected exception: " + e);
        }
        try {
            UploadFileAction.validateToken("not-a-valid-token", new String[1]);
            fail("malformed token should be rejected");
        } catch (UploadFileAction.InvalidateTokenExecption expected) {
            // expected
        } catch (Exception e) {
            fail("unexpected exception: " + e);
        }
    }

    @Test
    public void rejectsTokensWithPipeInFilename() {
        try {
            String token = UploadFileAction.getToken(4, "alice-a|b.jpg");
            UploadFileAction.validateToken(token, new String[1]);
            fail("token with pipe should be rejected");
        } catch (UploadFileAction.InvalidateTokenExecption expected) {
            // expected
        } catch (Exception e) {
            fail("unexpected exception: " + e);
        }
    }
}
