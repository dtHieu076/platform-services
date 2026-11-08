package com.workflowplatform.core.identityaccess.authentication;

import com.workflowplatform.core.identityaccess.authentication.dto.request.SwitchOrganizationRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.response.AuthenticationSessionResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.response.LogoutResponse;
import com.workflowplatform.core.identityaccess.authentication.integration.JwtParserPort;
import com.workflowplatform.core.identityaccess.authentication.service.AuthenticationSessionService;
import com.workflowplatform.core.identityaccess.authentication.web.RefreshTokenCookieFactory;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class TokenController {

    private static final String REFRESH_COOKIE_NAME = "refresh_token";

    private final AuthenticationSessionService sessionService;
    private final RefreshTokenCookieFactory cookies;
    private final JwtParserPort jwtParser;

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthenticationSessionResponse>> refresh(
            @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String token,
            HttpServletRequest request) {

        AuthenticationSessionResponse response = sessionService.refresh(token, request.getRemoteAddr(),
                userAgent(request));

        Duration maxAge = Duration.between(Instant.now(), response.refreshTokenExpiresAt());
        var cookie = cookies.create(response.rawRefreshToken(), maxAge);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.success(response));
    }

    @PostMapping("/switch-organization")
    public ResponseEntity<ApiResponse<AuthenticationSessionResponse>> switchOrganization(
            @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String token,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String auth,
            @Valid @RequestBody SwitchOrganizationRequest request,
            HttpServletRequest httpRequest) {

        if (auth == null || !auth.startsWith("Bearer ")) {
            throw BusinessException.of(ErrorCode.UNAUTHENTICATED, "Access token required");
        }
        var parsed = jwtParser
                .parse(auth.substring(7))
                .orElseThrow(() -> BusinessException.of(ErrorCode.UNAUTHENTICATED));

        AuthenticationSessionResponse response = sessionService.switchOrganization(
                parsed.userId(),
                token,
                request.organizationId(),
                httpRequest.getRemoteAddr(),
                userAgent(httpRequest));

        Duration maxAge = Duration.between(Instant.now(), response.refreshTokenExpiresAt());
        var cookie = cookies.create(response.rawRefreshToken(), maxAge);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.success(response));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<LogoutResponse>> logout(
            @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String token,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String auth) {

        String accessToken = (auth != null && auth.startsWith("Bearer ")) ? auth.substring(7) : null;
        LogoutResponse response = sessionService.logout(token, accessToken);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.clear().toString())
                .body(ApiResponse.success(response));
    }

    private String userAgent(HttpServletRequest r) {
        String v = r.getHeader("User-Agent");
        return v == null ? "unknown" : v.substring(0, Math.min(v.length(), 512));
    }
}