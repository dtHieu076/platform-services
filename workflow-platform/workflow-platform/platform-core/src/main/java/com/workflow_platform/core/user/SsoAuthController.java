package com.workflow_platform.core.user;

import com.workflow_platform.core.user.dto.ConfigureSsoRequest;
import com.workflow_platform.core.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth/sso")
@RequiredArgsConstructor
@Validated
@Tag(name = "SSO Authentication", description = "Endpoints for configuring and checking SSO OpenID providers connections")
public class SsoAuthController {

    private final UserService userService;

    @PostMapping("/config")
    @Operation(summary = "Configure SSO Provider", description = "Registers OIDC / OAuth2 endpoints and secrets to enable secure corporate SSO login.")
    public ApiResponse<Void> configureSSO(@RequestBody @Valid ConfigureSsoRequest request) {
        userService.configureSSO(request);
        return ApiResponse.success(null);
    }

    @PostMapping("/test-connection")
    @Operation(summary = "Test SSO Issuer Connection", description = "Validates secure handshakes against OIDC well-known configuration endpoint without persisting changes.")
    public ApiResponse<Object> testSSOConnection() {
        return ApiResponse.success(userService.testSSOConnection());
    }
}