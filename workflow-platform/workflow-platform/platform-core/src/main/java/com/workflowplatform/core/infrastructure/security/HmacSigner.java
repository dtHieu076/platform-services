package com.workflowplatform.core.infrastructure.security;

/** Signs outbound webhook payloads with HMAC-SHA256 (UC-68, BR-023). */
public interface HmacSigner {

    /** Returns the hex-encoded HMAC-SHA256 signature of the payload using the given secret. */
    String sign(String payload, String secret);
}
