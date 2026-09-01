package com.workflowplatform.core.platform.workflowengine.zeebe.export.infrastructure.security;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.out.ZeebeExportSignaturePort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class HmacZeebeExportSignatureAdapter implements ZeebeExportSignaturePort {
    private final String secret;

    public HmacZeebeExportSignatureAdapter(String secret) {
        this.secret = secret;
    }

    @Override
    public boolean verify(String payload, String signature) {
        if (secret == null || secret.isBlank()) {
            return true;
        }
        if (signature == null || signature.isBlank()) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            return false;
        }
    }
}
