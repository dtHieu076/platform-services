package com.workflow_platform.core.user;

import com.workflow_platform.core.user.dto.*;
import com.workflow_platform.core.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Validated
@Tag(name = "User Management", description = "Endpoints for operator/admin profile settings, roles mappings, and workspace restrictions")
public class UserController {

    private final UserService userService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create Portal User", description = "Registers a new operator/process-owner account.")
    public ApiResponse<UserResponse> createUser(@RequestBody @Valid CreateUserRequest request) {
        return ApiResponse.success(userService.createUser(request));
    }

    @GetMapping
    @Operation(summary = "List Users", description = "Retrieves all platform users with filtering capabilities.")
    public ApiResponse<List<UserResponse>> listUsers(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID roleId,
            @RequestParam(required = false) String search) {
        return ApiResponse.success(userService.listUsers(status, roleId, search));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get User Profile", description = "Retrieves profile settings, assigned role permissions, and active team boundaries.")
    public ApiResponse<UserResponse> getUserById(@PathVariable UUID id) {
        return ApiResponse.success(userService.getUserById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update User Profile", description = "Updates a user's display name or status flag.")
    public ApiResponse<UserResponse> updateUser(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateUserRequest request) {
        return ApiResponse.success(userService.updateUser(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete User Profile", description = "Applies soft-delete status on a user profile.")
    public ApiResponse<Void> deleteUser(@PathVariable UUID id) {
        userService.deleteUser(id);
        return ApiResponse.success(null);
    }

    @PutMapping("/{id}/roles")
    @Operation(summary = "Update Assigned Roles", description = "Saves an updated list of assigned roles, triggering access permission recalculations.")
    public ApiResponse<Void> updateRoles(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateUserRolesRequest request) {
        userService.updateRoles(id, request);
        return ApiResponse.success(null);
    }

    @PutMapping("/{id}/team-scopes")
    @Operation(summary = "Update Team Scopes", description = "Limits user administration and process tracking capabilities strictly within specified team scopes.")
    public ApiResponse<Void> updateTeamScopes(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateUserTeamScopesRequest request) {
        userService.updateTeamScopes(id, request);
        return ApiResponse.success(null);
    }
}