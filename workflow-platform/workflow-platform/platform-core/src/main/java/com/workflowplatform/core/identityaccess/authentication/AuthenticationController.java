package com.workflowplatform.core.identityaccess.authentication;

import com.workflowplatform.core.identityaccess.authentication.config.AuthenticationSessionProperties;
import com.workflowplatform.core.identityaccess.authentication.dto.AuthenticationContracts.AuthenticationSessionResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.AuthenticationContracts.GoogleLoginRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.AuthenticationContracts.LocalLoginRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.AuthenticationContracts.LogoutResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.AuthenticationContracts.SwitchOrganizationRequest;
import com.workflowplatform.core.identityaccess.authentication.service.AuthenticationService;
import com.workflowplatform.core.identityaccess.authentication.web.RefreshTokenCookieFactory;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.AcceptInvitationWithGoogleRequest;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.web.ApiResponse;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthenticationController {

  private final AuthenticationService authenticationService;
  private final RefreshTokenCookieFactory cookies;
  private final AuthenticationSessionProperties properties;

  @PostMapping("/login")
  public ResponseEntity<ApiResponse<AuthenticationSessionResponse>> login(
      @Valid @RequestBody LocalLoginRequest request, HttpServletRequest http) {

    var response = authenticationService.login(request, http.getRemoteAddr(), userAgent(http));
    return withRefreshCookie(response);
  }

  @PostMapping("/google-login")
  public ResponseEntity<ApiResponse<AuthenticationSessionResponse>> googleLogin(
      @RequestBody GoogleLoginRequest request, HttpServletRequest http) {

    var response =
        authenticationService.loginWithGoogle(
            request.idToken(), http.getRemoteAddr(), userAgent(http));
    return withRefreshCookie(response);
  }

  @PostMapping("/accept-invitation/google")
  public ResponseEntity<ApiResponse<AuthenticationSessionResponse>> acceptInvitationWithGoogle(
      @Valid @RequestBody AcceptInvitationWithGoogleRequest request, HttpServletRequest http) {

    var response =
        authenticationService.acceptInvitationWithGoogle(
            request.token(), request.idToken(), http.getRemoteAddr(), userAgent(http));
    return withRefreshCookie(response);
  }

  @PostMapping("/refresh")
  public ResponseEntity<ApiResponse<AuthenticationSessionResponse>> refresh(
      HttpServletRequest http) {

    String rawRefreshToken = readRefreshCookie(http);
    var response =
        authenticationService.refresh(rawRefreshToken, http.getRemoteAddr(), userAgent(http));
    return withRefreshCookie(response);
  }

  @PostMapping("/switch-organization")
  public ResponseEntity<ApiResponse<AuthenticationSessionResponse>> switchOrganization(
      @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String auth,
      @Valid @RequestBody SwitchOrganizationRequest request,
      HttpServletRequest http) {

    String rawAccessToken = extractBearer(auth);
    String rawRefreshToken = readRefreshCookie(http);

    var response =
        authenticationService.switchOrganization(
            rawAccessToken,
            rawRefreshToken,
            request.organizationId(),
            http.getRemoteAddr(),
            userAgent(http));

    return withRefreshCookie(response);
  }

  @PostMapping("/logout")
  public ResponseEntity<ApiResponse<LogoutResponse>> logout(
      @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String auth,
      HttpServletRequest http) {

    String rawAccessToken = (auth != null && auth.startsWith("Bearer ")) ? auth.substring(7) : null;
    String rawRefreshToken = readRefreshCookie(http);

    LogoutResponse response = authenticationService.logout(rawRefreshToken, rawAccessToken);

    return ResponseEntity.ok()
        .header(HttpHeaders.SET_COOKIE, cookies.clear().toString())
        .body(ApiResponse.success(response));
  }

  // ============================================================
  // Helpers
  // ============================================================

  private ResponseEntity<ApiResponse<AuthenticationSessionResponse>> withRefreshCookie(
      AuthenticationSessionResponse response) {
    Duration maxAge = Duration.between(Instant.now(), response.refreshTokenExpiresAt());
    var cookie = cookies.create(response.rawRefreshToken(), maxAge);
    return ResponseEntity.ok()
        .header(HttpHeaders.SET_COOKIE, cookie.toString())
        .body(ApiResponse.success(response));
  }

  private String readRefreshCookie(HttpServletRequest request) {
    Cookie[] cookieArray = request.getCookies();
    if (cookieArray == null) {
      return null;
    }
    String name = properties.refreshCookieName();
    for (Cookie c : cookieArray) {
      if (name.equals(c.getName())) {
        return c.getValue();
      }
    }
    return null;
  }

  private static String extractBearer(String auth) {
    if (auth == null || !auth.startsWith("Bearer ")) {
      throw BusinessException.of(ErrorCode.UNAUTHENTICATED, "Access token required");
    }
    return auth.substring(7);
  }

  private static String userAgent(HttpServletRequest r) {
    String v = r.getHeader("User-Agent");
    return v == null ? "unknown" : v.substring(0, Math.min(v.length(), 512));
  }
}
