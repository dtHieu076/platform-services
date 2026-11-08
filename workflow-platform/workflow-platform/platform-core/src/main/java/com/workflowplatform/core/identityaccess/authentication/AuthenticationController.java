package com.workflowplatform.core.identityaccess.authentication;

import com.workflowplatform.core.identityaccess.authentication.dto.request.GoogleLoginRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.request.LocalLoginRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.response.AuthenticationSessionResponse;
import com.workflowplatform.core.identityaccess.authentication.service.AuthenticationLoginService;
import com.workflowplatform.core.identityaccess.authentication.web.RefreshTokenCookieFactory;
import com.workflowplatform.core.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthenticationController {

    private final AuthenticationLoginService loginService;
    private final RefreshTokenCookieFactory cookies;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthenticationSessionResponse>> login(
            @Valid @RequestBody LocalLoginRequest request, HttpServletRequest http) {

        AuthenticationSessionResponse response = loginService.login(request, http.getRemoteAddr(), userAgent(http));
        Duration maxAge = Duration.between(Instant.now(), response.refreshTokenExpiresAt());
        var cookie = cookies.create(response.rawRefreshToken(), maxAge);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.success(response));
    }

    @PostMapping("/google-login")
    public ResponseEntity<ApiResponse<AuthenticationSessionResponse>> googleLogin(
            @RequestBody GoogleLoginRequest request,
            HttpServletRequest http) {

        AuthenticationSessionResponse response = loginService.loginWithGoogle(request.idToken(), http.getRemoteAddr(),
                userAgent(http));

        Duration maxAge = Duration.between(Instant.now(), response.refreshTokenExpiresAt());
        var cookie = cookies.create(response.rawRefreshToken(), maxAge);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.success(response));
    }

    private String userAgent(HttpServletRequest r) {
        String v = r.getHeader("User-Agent");
        return v == null ? "unknown" : v.substring(0, Math.min(v.length(), 512));
    }
}
