package com.workflowplatform.core.platform.security.crypto;

public interface HmacSigner {
    String sign(String payload, String secret);
    boolean verify(String payload, String secret, String signature);
}
