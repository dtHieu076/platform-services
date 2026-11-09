package com.workflowplatform.core.identityaccess.authentication;

import com.workflowplatform.core.identityaccess.authentication.dto.SsoContracts.CompleteSsoCallbackRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.SsoContracts.ConfigureSsoRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.SsoContracts.DisableSsoRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.SsoContracts.SsoAuthorizeRedirectResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.SsoContracts.SsoCallbackResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.SsoContracts.SsoConfigurationResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.SsoContracts.SsoConnectionTestResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.SsoContracts.TestSsoConnectionRequest;
import com.workflowplatform.core.identityaccess.authentication.service.SsoService;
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

    private final SsoService ssoService;

    @GetMapping("/config")
    public ResponseEntity<ApiResponse<SsoConfigurationResponse>> getConfig() {
        return ResponseEntity.ok(ApiResponse.success(ssoService.getConfig()));
    }

    @PostMapping("/config")
    public ResponseEntity<ApiResponse<SsoConfigurationResponse>> configure(
            @RequestBody ConfigureSsoRequest request) {
        return ResponseEntity.ok(ApiResponse.success(ssoService.configure(request)));
    }

    @PostMapping("/disable")
    public ResponseEntity<ApiResponse<SsoConfigurationResponse>> disable(
            @RequestBody DisableSsoRequest request) {
        return ResponseEntity.ok(ApiResponse.success(ssoService.disable(request)));
    }

    @PostMapping("/test-connection")
    public ResponseEntity<ApiResponse<SsoConnectionTestResponse>> testConnection(
            @RequestBody TestSsoConnectionRequest request) {
        return ResponseEntity.ok(ApiResponse.success(ssoService.testConnection(request)));
    }

    @GetMapping("/authorize")
    public ResponseEntity<ApiResponse<SsoAuthorizeRedirectResponse>> authorize(
            @RequestParam String redirectUri) {
        return ResponseEntity.ok(ApiResponse.success(ssoService.authorize(redirectUri)));
    }

    @GetMapping("/callback")
    public ResponseEntity<ApiResponse<SsoCallbackResponse>> callback(
            @RequestParam String code,
            @RequestParam String state,
            @RequestParam String redirectUri) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        ssoService.completeCallback(new CompleteSsoCallbackRequest(code, state, redirectUri))));
    }
}