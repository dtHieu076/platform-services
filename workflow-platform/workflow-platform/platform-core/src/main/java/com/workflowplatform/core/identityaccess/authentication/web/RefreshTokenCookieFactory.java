package com.workflowplatform.core.identityaccess.authentication.web;

import com.workflowplatform.core.identityaccess.authentication.config.AuthenticationSessionProperties;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RefreshTokenCookieFactory {

    private final AuthenticationSessionProperties properties;

    public ResponseCookie create(String token, Duration maxAge) {
        return ResponseCookie.from(properties.refreshCookieName(), token)
                .httpOnly(true)
                .secure(properties.refreshCookieSecure())
                .sameSite(properties.refreshCookieSameSite())
                .path(properties.refreshCookiePath())
                .maxAge(maxAge)
                .build();
    }

    public ResponseCookie clear() {
        return create("", Duration.ZERO);
    }
}