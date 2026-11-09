package com.workflowplatform.core.identityaccess.lookup;

import java.util.Set;
import java.util.UUID;

public final class LookupContracts {

    private LookupContracts() {
    }

    public record IdentityResponse(
            UUID id,
            String email,
            String displayName,
            boolean disabled,
            Set<String> roles,
            Set<UUID> teamScopeIds) {

        public IdentityResponse {
            roles = roles == null ? Set.of() : Set.copyOf(roles);
            teamScopeIds = teamScopeIds == null ? Set.of() : Set.copyOf(teamScopeIds);
        }

        /** Trạng thái suy diễn từ cờ disabled — dùng cho display. */
        public String status() {
            return disabled ? "disabled" : "active";
        }
    }

    public record TeamLookupResponse(UUID id, String name, String displayName) {
    }
}