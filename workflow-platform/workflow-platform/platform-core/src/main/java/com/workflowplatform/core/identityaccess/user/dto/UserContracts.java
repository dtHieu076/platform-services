package com.workflowplatform.core.identityaccess.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class UserContracts {

    private UserContracts() {
    }

    public record CreateUserRequest(
            @NotBlank(message = "Email không được để trống") @Email(message = "Email không đúng định dạng") @Size(max = 254) String email,
            @NotBlank(message = "Tên hiển thị không được để trống") @Size(min = 2, max = 120) String displayName,
            Set<String> roles,
            Set<UUID> teamScopeIds,
            boolean sendInvitation) {

        public CreateUserRequest {
            roles = roles == null ? Set.of() : Set.copyOf(roles);
            teamScopeIds = teamScopeIds == null ? Set.of() : Set.copyOf(teamScopeIds);
        }
    }

    /** Dùng chung cho PUT /users/me và PUT /users/{id} — cùng signature. */
    public record UpdateProfileRequest(
            @NotBlank @Size(min = 2, max = 120) String displayName) {
    }

    public record ListUsersRequest(
            Integer page, Integer pageSize, String search, UUID teamId, String status, String role) {

        public static final int DEFAULT_PAGE = 1;
        public static final int DEFAULT_PAGE_SIZE = 20;

        public int safePage() {
            return page == null || page < 1 ? DEFAULT_PAGE : page;
        }

        public int safePageSize() {
            return pageSize == null || pageSize <= 0 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, 100);
        }
    }

    public record LookupUsersRequest(String search, Integer limit) {
        public int safeLimit() {
            return limit == null || limit <= 0 ? 20 : Math.min(limit, 50);
        }
    }

    public record ReplaceUserRolesRequest(Set<String> roles) {
        public ReplaceUserRolesRequest {
            roles = roles == null ? Set.of() : Set.copyOf(roles);
        }
    }

    public record ReplaceUserTeamScopesRequest(Set<UUID> teamIds) {
        public ReplaceUserTeamScopesRequest {
            teamIds = teamIds == null ? Set.of() : Set.copyOf(teamIds);
        }
    }

    public record UserResponse(
            UUID id,
            String email,
            String displayName,
            Set<String> roles,
            Set<UUID> teamScopeIds,
            boolean disabled,
            Instant createdAt,
            Instant updatedAt,
            Instant lastLoginAt) {
    }

    public record UserDetailResponse(
            UUID id,
            String email,
            String displayName,
            Set<String> roles,
            Set<UUID> teamScopeIds,
            Map<UUID, String> teamNames,
            boolean disabled,
            Instant createdAt,
            Instant updatedAt,
            Instant lastLoginAt) {
    }

    public record UserLookupResponse(UUID id, String email, String displayName) {
    }

    public record UserPageResponse(List<UserResponse> items, long totalItems, int page, int pageSize) {
        public UserPageResponse {
            items = items == null ? List.of() : List.copyOf(items);
        }
    }

    public record UserProfileResponse(
            UUID id,
            String email,
            String displayName,
            Set<String> roles,
            Set<UUID> teamScopeIds,
            Instant lastLoginAt) {
    }

    public record UserActivityHistoryResponse(
            List<String> items, long totalItems, int page, int pageSize) {
        public UserActivityHistoryResponse {
            items = items == null ? List.of() : List.copyOf(items);
        }
    }
}