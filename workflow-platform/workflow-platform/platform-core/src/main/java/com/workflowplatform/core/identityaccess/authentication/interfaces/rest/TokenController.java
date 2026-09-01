package com.workflowplatform.core.identityaccess.authentication.interfaces.rest;

import com.workflowplatform.core.identityaccess.authentication.application.port.in.GetRevokedTokenStatusUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.LogoutUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.RefreshAuthenticationTokenUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.query.GetRevokedTokenStatusQuery;
import com.workflowplatform.core.identityaccess.authentication.application.view.RevokedTokenStatusView;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.mapper.TokenRestMapper;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.request.LogoutRequest;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.request.RefreshAuthenticationTokenRequest;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.response.LogoutResponse;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.response.TokenRefreshResponse;
import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller tiếp nhận các yêu cầu quản lý và làm mới phiên truy cập (Session Lifecycle - UC-UR-13).
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class TokenController {

    private final RefreshAuthenticationTokenUseCase refreshUseCase;
    private final LogoutUseCase logoutUseCase;
    private final GetRevokedTokenStatusUseCase revokedStatusUseCase;
    private final TokenRestMapper mapper;

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<TokenRefreshResponse>> refresh(
            @Valid @RequestBody RefreshAuthenticationTokenRequest request) {
        var command = mapper.toCommand(request);
        var view = refreshUseCase.execute(command);
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<LogoutResponse>> logout(
            @Valid @RequestBody LogoutRequest request) {
        var command = mapper.toCommand(request);
        var view = logoutUseCase.execute(command);
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
    }

    @GetMapping("/revoked-token/status")
    public ResponseEntity<ApiResponse<RevokedTokenStatusView>> revokedStatus(
            @RequestParam("token") String token) {
        var query = new GetRevokedTokenStatusQuery(token);
        var view = revokedStatusUseCase.execute(query);
        return ResponseEntity.ok(ApiResponse.success(view));
    }
}