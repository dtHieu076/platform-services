package com.workflowplatform.core.infrastructure.security;

import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

/** Default implementation of {@link HmacSigner}. */
@Component
public class HmacSignerImpl implements HmacSigner {

    private static final String ALGORITHM = "HmacSHA256";

    @Override
    public String sign(String payload, String secret) {
        try {
            // Step 1: initialize the MAC with the shared secret
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM));

            // Step 2: compute the signature and hex-encode it
            byte[] signatureBytes = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(signatureBytes);
        } catch (Exception ex) {
            throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Failed to sign webhook payload");
        }
    }
}
