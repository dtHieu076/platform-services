package com.workflowplatform.core.identityaccess.user;

import com.workflowplatform.core.identityaccess.user.dto.request.AdminResetUserPasswordRequest;
import com.workflowplatform.core.identityaccess.user.dto.request.ChangeMyPasswordRequest;
import com.workflowplatform.core.identityaccess.user.dto.response.PasswordChangeResponse;
import com.workflowplatform.core.identityaccess.user.dto.response.PasswordResetResponse;
import com.workflowplatform.core.identityaccess.user.service.UserPasswordService;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserPasswordController {

  private final UserPasswordService passwordService;
  private final ActorContextPort actorContext;

  @PutMapping("/me/password")
  public ResponseEntity<ApiResponse<PasswordChangeResponse>> changeMyPassword(
      @Valid @RequestBody ChangeMyPasswordRequest request, HttpServletRequest httpServletRequest) {

    UUID userId = actorContext.requireCurrentActor().id();
    PasswordChangeResponse response =
        passwordService.changeMyPassword(
            userId,
            request,
            resolveClientIp(httpServletRequest),
            resolveUserAgent(httpServletRequest));
    return ResponseEntity.ok(ApiResponse.success(response));
  }

  @PostMapping("/{id}/password-reset")
  public ResponseEntity<ApiResponse<PasswordResetResponse>> adminReset(
      @PathVariable("id") UUID targetUserId,
      @Valid @RequestBody AdminResetUserPasswordRequest request,
      HttpServletRequest httpServletRequest) {

    UUID adminId = actorContext.requireCurrentActor().id();
    PasswordResetResponse response =
        passwordService.adminReset(
            adminId,
            targetUserId,
            request,
            resolveClientIp(httpServletRequest),
            resolveUserAgent(httpServletRequest));
    return ResponseEntity.ok(ApiResponse.success(response));
  }

  private String resolveClientIp(HttpServletRequest request) {
    if (request == null) {
      return "unknown";
    }
    return Optional.ofNullable(request.getHeader("X-Forwarded-For"))
        .filter(ip -> !ip.isBlank())
        .map(ip -> ip.split(",")[0].trim())
        .orElseGet(() -> Optional.ofNullable(request.getRemoteAddr()).orElse("unknown"));
  }

  private String resolveUserAgent(HttpServletRequest request) {
    if (request == null) {
      return "unknown";
    }
    return Optional.ofNullable(request.getHeader("User-Agent"))
        .filter(ua -> !ua.isBlank())
        .orElse("unknown");
  }
}
