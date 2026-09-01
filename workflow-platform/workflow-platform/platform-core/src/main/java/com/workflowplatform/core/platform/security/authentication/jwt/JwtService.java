package com.workflowplatform.core.platform.security.authentication.jwt;

import java.time.Duration;
import java.util.Map;

public interface JwtService {
    String issueToken(String subject, Map<String, Object> claims, Duration ttl);
    Map<String, Object> parseClaims(String token);
    String subject(String token);
}
