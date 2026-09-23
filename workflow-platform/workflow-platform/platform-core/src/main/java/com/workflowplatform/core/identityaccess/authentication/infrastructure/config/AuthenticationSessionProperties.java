package com.workflowplatform.core.identityaccess.authentication.infrastructure.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "platform.security.session")
public record AuthenticationSessionProperties(
        Duration accessTokenTtl,
        Duration refreshTokenTtl,
        Duration absoluteSessionTtl,
        String refreshCookieName,
        String refreshCookiePath,
        boolean refreshCookieSecure,
        String refreshCookieSameSite,
        int refreshTokenBytes) {
    public AuthenticationSessionProperties {
        accessTokenTtl = accessTokenTtl == null ? Duration.ofMinutes(15) : accessTokenTtl;
        refreshTokenTtl = refreshTokenTtl == null ? Duration.ofDays(14) : refreshTokenTtl;
        absoluteSessionTtl = absoluteSessionTtl == null ? Duration.ofDays(30) : absoluteSessionTtl;
        refreshCookieName = blank(refreshCookieName) ? "refresh_token" : refreshCookieName;
        refreshCookiePath = blank(refreshCookiePath) ? "/api/v1/auth" : refreshCookiePath;
        refreshCookieSameSite = blank(refreshCookieSameSite) ? "Strict" : refreshCookieSameSite;
        refreshTokenBytes = refreshTokenBytes < 32 ? 32 : refreshTokenBytes;
    }
    private static boolean blank(String value) { return value == null || value.isBlank(); }
}
