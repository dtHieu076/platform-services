package com.workflowplatform.core.platform.security.crypto;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class HmacSignerImpl implements HmacSigner {
    @Override
    public String sign(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to sign payload", ex);
        }
    }

    @Override
    public boolean verify(String payload, String secret, String signature) {
        return sign(payload, secret).equalsIgnoreCase(signature);
    }
}
