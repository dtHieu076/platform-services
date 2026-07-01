package com.yourplatform.core.user;

import com.yourplatform.core.common.response.ApiResponse;
import com.yourplatform.core.user.dto.SsoConfigRequest;
import com.yourplatform.core.user.dto.SsoTestConnectionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * REST controller for SSO / centralized authentication configuration (UC-52).
 */
@RestController
@RequestMapping("/api/v1/auth/sso")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "APIs for configuring SSO / centralized authentication (OIDC/SAML)")
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Configure SSO", description = "UC-52: configure SSO provider settings (client id, issuer URL, etc.)")
    @PostMapping("/config")
    public ResponseEntity<ApiResponse<Map<String, Object>>> configureSso(@Valid @RequestBody SsoConfigRequest request) {
        Map<String, Object> response = authService.configureSso(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Test SSO connection", description = "UC-52: test connectivity to the configured SSO provider before activating it")
    @PostMapping("/test-connection")
    public ResponseEntity<ApiResponse<SsoTestConnectionResponse>> testSsoConnection(@Valid @RequestBody SsoConfigRequest request) {
        SsoTestConnectionResponse response = authService.testSsoConnection(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
