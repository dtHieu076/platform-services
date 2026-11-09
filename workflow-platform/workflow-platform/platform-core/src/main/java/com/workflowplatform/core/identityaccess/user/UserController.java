package com.workflowplatform.core.identityaccess.user;

import com.workflowplatform.core.identityaccess.user.dto.PasswordContracts.AdminResetUserPasswordRequest;
import com.workflowplatform.core.identityaccess.user.dto.PasswordContracts.ChangeMyPasswordRequest;
import com.workflowplatform.core.identityaccess.user.dto.PasswordContracts.PasswordChangeResponse;
import com.workflowplatform.core.identityaccess.user.dto.PasswordContracts.PasswordResetResponse;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.CreateUserRequest;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.ListUsersRequest;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.LookupUsersRequest;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.ReplaceUserRolesRequest;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.ReplaceUserTeamScopesRequest;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UpdateProfileRequest;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UserActivityHistoryResponse;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UserDetailResponse;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UserLookupResponse;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UserPageResponse;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UserProfileResponse;
import com.workflowplatform.core.identityaccess.user.service.UserCommandService;
import com.workflowplatform.core.identityaccess.user.service.UserQueryService;
import com.workflowplatform.core.shared.web.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserCommandService commandService;
    private final UserQueryService queryService;

    // ============================================================
    // SELF-SERVICE (/users/me)
    // ============================================================

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getMyProfile() {
        return ResponseEntity.ok(ApiResponse.success(queryService.getMyProfile()));
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateMyProfile(
            @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.success(commandService.updateMyProfile(request)));
    }

    @PutMapping("/me/password")
    public ResponseEntity<ApiResponse<PasswordChangeResponse>> changeMyPassword(
            @Valid @RequestBody ChangeMyPasswordRequest request, HttpServletRequest http) {

        PasswordChangeResponse response = commandService.changeMyPassword(
                request, resolveClientIp(http), resolveUserAgent(http));
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // ============================================================
    // ADMIN CRUD (/users)
    // ============================================================

    @PostMapping
    public ResponseEntity<ApiResponse<UserDetailResponse>> create(
            @Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(commandService.create(request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<UserPageResponse>> list(
            @ModelAttribute ListUsersRequest request) {
        return ResponseEntity.ok(ApiResponse.success(queryService.list(request)));
    }

    @GetMapping("/lookup")
    public ResponseEntity<ApiResponse<List<UserLookupResponse>>> lookup(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(
                ApiResponse.success(queryService.lookup(new LookupUsersRequest(search, limit))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserDetailResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(queryService.getById(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<UserDetailResponse>> updateProfile(
            @PathVariable UUID id, @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.success(commandService.updateProfile(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> disable(
            @PathVariable UUID id, @RequestParam(required = false) String reason) {
        commandService.disable(id, reason);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/roles")
    public ResponseEntity<ApiResponse<UserDetailResponse>> replaceRoles(
            @PathVariable UUID id, @RequestBody ReplaceUserRolesRequest request) {
        return ResponseEntity.ok(ApiResponse.success(commandService.replaceRoles(id, request)));
    }

    @PutMapping("/{id}/team-scopes")
    public ResponseEntity<ApiResponse<UserDetailResponse>> replaceTeamScopes(
            @PathVariable UUID id, @RequestBody ReplaceUserTeamScopesRequest request) {
        return ResponseEntity.ok(
                ApiResponse.success(commandService.replaceTeamScopes(id, request)));
    }

    @GetMapping("/{id}/activity-history")
    public ResponseEntity<ApiResponse<UserActivityHistoryResponse>> activity(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ResponseEntity.ok(
                ApiResponse.success(queryService.getActivityHistory(id, page, pageSize)));
    }

    // ============================================================
    // ADMIN PASSWORD RESET
    // ============================================================

    @PostMapping("/{id}/password-reset")
    public ResponseEntity<ApiResponse<PasswordResetResponse>> adminReset(
            @PathVariable("id") UUID targetUserId,
            @Valid @RequestBody AdminResetUserPasswordRequest request,
            HttpServletRequest http) {

        PasswordResetResponse response = commandService.adminReset(
                targetUserId, request, resolveClientIp(http), resolveUserAgent(http));
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // ============================================================
    // Helpers
    // ============================================================

    private static String resolveClientIp(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }
        return Optional.ofNullable(request.getHeader("X-Forwarded-For"))
                .filter(ip -> !ip.isBlank())
                .map(ip -> ip.split(",")[0].trim())
                .orElseGet(() -> Optional.ofNullable(request.getRemoteAddr()).orElse("unknown"));
    }

    private static String resolveUserAgent(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }
        return Optional.ofNullable(request.getHeader("User-Agent"))
                .filter(ua -> !ua.isBlank())
                .orElse("unknown");
    }
}