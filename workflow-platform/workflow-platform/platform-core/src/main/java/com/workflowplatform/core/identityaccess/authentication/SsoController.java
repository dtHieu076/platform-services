package com.workflowplatform.core.identityaccess.authentication;

import com.workflowplatform.core.identityaccess.authentication.dto.request.CompleteSsoCallbackRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.request.ConfigureSsoRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.request.DisableSsoRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.request.TestSsoConnectionRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.response.SsoAuthorizeRedirectResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.response.SsoCallbackResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.response.SsoConfigurationResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.response.SsoConnectionTestResponse;
import com.workflowplatform.core.identityaccess.authentication.service.SsoConfigurationService;
import com.workflowplatform.core.identityaccess.authentication.service.SsoFlowService;
import com.workflowplatform.core.shared.web.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth/sso")
@RequiredArgsConstructor
public class SsoController {

  private final SsoConfigurationService configService;
  private final SsoFlowService flowService;

  // ============================================================
  // CONFIG
  // ============================================================

  @GetMapping("/config")
  public ResponseEntity<ApiResponse<SsoConfigurationResponse>> getConfig() {
    return ResponseEntity.ok(ApiResponse.success(configService.getConfig()));
  }

  @PostMapping("/config")
  public ResponseEntity<ApiResponse<SsoConfigurationResponse>> configure(
      @RequestBody ConfigureSsoRequest request) {
    return ResponseEntity.ok(ApiResponse.success(configService.configure(request)));
  }

  @PostMapping("/disable")
  public ResponseEntity<ApiResponse<SsoConfigurationResponse>> disable(
      @RequestBody DisableSsoRequest request) {
    return ResponseEntity.ok(ApiResponse.success(configService.disable(request)));
  }

  @PostMapping("/test-connection")
  public ResponseEntity<ApiResponse<SsoConnectionTestResponse>> testConnection(
      @RequestBody TestSsoConnectionRequest request) {
    return ResponseEntity.ok(ApiResponse.success(configService.testConnection(request)));
  }

  // ============================================================
  // AUTHORIZE / CALLBACK
  // ============================================================

  @GetMapping("/authorize")
  public ResponseEntity<ApiResponse<SsoAuthorizeRedirectResponse>> authorize(
      @RequestParam String redirectUri) {
    return ResponseEntity.ok(ApiResponse.success(flowService.startAuthorize(redirectUri)));
  }

  @GetMapping("/callback")
  public ResponseEntity<ApiResponse<SsoCallbackResponse>> callback(
      @RequestParam String code,
      @RequestParam String state,
      @RequestParam String redirectUri) {
    return ResponseEntity.ok(
        ApiResponse.success(
            flowService.completeCallback(
                new CompleteSsoCallbackRequest(code, state, redirectUri))));
  }
}
