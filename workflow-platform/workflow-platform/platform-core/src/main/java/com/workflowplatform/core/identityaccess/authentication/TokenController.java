package com.workflowplatform.core.identityaccess.authentication;

import com.workflowplatform.core.identityaccess.authentication.dto.response.AuthenticationSessionResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.response.LogoutResponse;
import com.workflowplatform.core.identityaccess.authentication.service.AuthenticationSessionService;
import com.workflowplatform.core.identityaccess.authentication.web.RefreshTokenCookieFactory;
import com.workflowplatform.core.shared.web.ApiResponse;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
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

  // ============================================================
  // REFRESH
  // ============================================================

  @PostMapping("/refresh")
  public ResponseEntity<ApiResponse<AuthenticationSessionResponse>> refresh(
      @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String token,
      HttpServletRequest request) {

    AuthenticationSessionResponse response =
        sessionService.refresh(token, request.getRemoteAddr(), userAgent(request));

    Duration maxAge =
        Duration.between(Instant.now(), response.refreshTokenExpiresAt());
    var cookie = cookies.create(response.rawRefreshToken(), maxAge);

    return ResponseEntity.ok()
        .header(HttpHeaders.SET_COOKIE, cookie.toString())
        .body(ApiResponse.success(response));
  }

  // ============================================================
  // LOGOUT
  // ============================================================

  @PostMapping("/logout")
  public ResponseEntity<ApiResponse<LogoutResponse>> logout(
      @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String token,
      @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String auth) {

    String accessToken =
        (auth != null && auth.startsWith("Bearer ")) ? auth.substring(7) : null;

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
