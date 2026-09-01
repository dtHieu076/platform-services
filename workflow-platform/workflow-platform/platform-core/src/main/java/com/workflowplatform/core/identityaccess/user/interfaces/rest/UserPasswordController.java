package com.workflowplatform.core.identityaccess.user.interfaces.rest;

import com.workflowplatform.core.identityaccess.user.application.port.in.AdminResetUserPasswordUseCase;
import com.workflowplatform.core.identityaccess.user.application.port.in.ChangeMyPasswordUseCase;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.mapper.UserPasswordRestMapper;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.request.AdminResetUserPasswordRequest;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.request.ChangeMyPasswordRequest;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.response.PasswordChangeResponse;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.response.PasswordResetResponse;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller tiếp nhận các yêu cầu đổi mật khẩu tự phục vụ và thiết lập lại mật khẩu quản trị (UC-UR-12).
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserPasswordController {

    private final ChangeMyPasswordUseCase changeUseCase;
    private final AdminResetUserPasswordUseCase resetUseCase;
    private final ActorContextPort actorContext;
    private final UserPasswordRestMapper mapper;

    public UserPasswordController(
            ChangeMyPasswordUseCase changeUseCase,
            AdminResetUserPasswordUseCase resetUseCase,
            ActorContextPort actorContext,
            UserPasswordRestMapper mapper) {
        this.changeUseCase = Objects.requireNonNull(changeUseCase, "changeUseCase");
        this.resetUseCase = Objects.requireNonNull(resetUseCase, "resetUseCase");
        this.actorContext = Objects.requireNonNull(actorContext, "actorContext");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @PutMapping("/me/password")
    public ResponseEntity<ApiResponse<PasswordChangeResponse>> changeMyPassword(
            @Valid @RequestBody ChangeMyPasswordRequest request,
            HttpServletRequest httpServletRequest) {
        UUID currentUserId = actorContext.requireCurrentActor().id();
        String clientIp = resolveClientIp(httpServletRequest);
        String userAgent = resolveUserAgent(httpServletRequest);

        var command = mapper.toCommand(currentUserId, request, clientIp, userAgent);
        var view = changeUseCase.execute(command);

        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
    }

    @PostMapping("/{id}/password-reset")
    public ResponseEntity<ApiResponse<PasswordResetResponse>> adminResetPassword(
            @PathVariable("id") UUID targetUserId,
            @Valid @RequestBody AdminResetUserPasswordRequest request,
            HttpServletRequest httpServletRequest) {
        UUID adminId = actorContext.requireCurrentActor().id();
        String clientIp = resolveClientIp(httpServletRequest);
        String userAgent = resolveUserAgent(httpServletRequest);

        var command = mapper.toCommand(adminId, targetUserId, request, clientIp, userAgent);
        var view = resetUseCase.execute(command);

        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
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
