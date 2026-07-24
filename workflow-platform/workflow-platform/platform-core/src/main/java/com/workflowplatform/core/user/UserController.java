package com.workflowplatform.core.user;

import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.user.dto.CreateUserRequest;
import com.workflowplatform.core.user.dto.UpdateRolesRequest;
import com.workflowplatform.core.user.dto.UpdateTeamScopesRequest;
import com.workflowplatform.core.user.dto.UpdateUserRequest;
import com.workflowplatform.core.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST controller for User account, role and scope management.
 * Covers UC-48 (CRUD), UC-49 (RBAC) and UC-50 (team scope). Fully
 * engine-independent.
 */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "User", description = "APIs for managing AdminUI user accounts, roles and team scopes")
public class UserController {

    private final UserService userService;

    @Operation(summary = "Create a user", description = "UC-48: create a new AdminUI user account")
    @PostMapping
    public ResponseEntity<ApiResponse<UserResponse>> create(@Valid @RequestBody CreateUserRequest request) {
        UserResponse response = userService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @Operation(summary = "List users", description = "UC-48: list AdminUI user accounts")
    @GetMapping
    public ResponseEntity<PageResponse<UserResponse>> list(
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "teamId", required = false) UUID teamId) {
        PageResponse<UserResponse> response = userService.list(page, pageSize, search, teamId);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get user detail", description = "UC-48: get a single user account by id")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> getById(@PathVariable("id") UUID id) {
        UserResponse response = userService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Update a user", description = "UC-48: update user profile information")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> update(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateUserRequest request) {
        UserResponse response = userService.update(id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Delete (disable) a user", description = "UC-48: soft-delete/disable a user account")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable("id") UUID id) {
        userService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @Operation(summary = "Update user roles", description = "UC-49: assign RBAC roles to a user")
    @PutMapping("/{id}/roles")
    public ResponseEntity<ApiResponse<UserResponse>> updateRoles(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateRolesRequest request) {
        UserResponse response = userService.updateRoles(id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Update user team scopes", description = "UC-50: restrict a user's visibility/actions to specific team(s)")
    @PutMapping("/{id}/team-scopes")
    public ResponseEntity<ApiResponse<UserResponse>> updateTeamScopes(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateTeamScopesRequest request) {
        UserResponse response = userService.updateTeamScopes(id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}