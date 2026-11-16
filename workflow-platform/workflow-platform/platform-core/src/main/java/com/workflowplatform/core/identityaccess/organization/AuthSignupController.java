package com.workflowplatform.core.identityaccess.organization;

import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.AcceptInvitationRequest;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.AcceptInvitationResponse;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.InvitationPreviewResponse;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.RegisterUserRequest;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.RegisterUserResponse;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.ResendVerificationRequest;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.VerifyEmailRequest;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.VerifyEmailResponse;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationInvitationService;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationSignupService;
import com.workflowplatform.core.shared.web.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthSignupController {

  private final OrganizationSignupService signupService;
  private final OrganizationInvitationService invitationService;

  @PostMapping("/register")
  public ResponseEntity<ApiResponse<RegisterUserResponse>> register(
      @Valid @RequestBody RegisterUserRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success(signupService.register(request)));
  }

  @PostMapping("/verify-email")
  public ResponseEntity<ApiResponse<VerifyEmailResponse>> verifyEmail(
      @Valid @RequestBody VerifyEmailRequest request) {
    return ResponseEntity.ok(ApiResponse.success(signupService.verifyEmail(request)));
  }

  @PostMapping("/resend-verification")
  public ResponseEntity<Void> resendVerification(
      @Valid @RequestBody ResendVerificationRequest request) {
    signupService.resendVerification(request);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/invitations/preview")
  public ResponseEntity<ApiResponse<InvitationPreviewResponse>> previewInvitation(
      @RequestParam String token) {
    return ResponseEntity.ok(ApiResponse.success(invitationService.preview(token)));
  }

  @PostMapping("/accept-invitation")
  public ResponseEntity<ApiResponse<AcceptInvitationResponse>> acceptInvitation(
      @Valid @RequestBody AcceptInvitationRequest request) {
    return ResponseEntity.ok(ApiResponse.success(invitationService.accept(request)));
  }
}
