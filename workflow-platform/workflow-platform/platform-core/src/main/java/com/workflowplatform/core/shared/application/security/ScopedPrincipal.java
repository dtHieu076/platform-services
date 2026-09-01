package com.workflowplatform.core.shared.application.security;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public interface ScopedPrincipal {
    UUID id();

    Set<String> roles();

    Set<UUID> teamScopeIds();

    default boolean hasRole(String role) {
        if (role == null || role.isBlank()) {
            return false;
        }
        String expected = normalizeRole(role);
        return roles().stream().map(ScopedPrincipal::normalizeRole).anyMatch(expected::equals);
    }

    default boolean isPlatformAdmin() {
        return hasRole("platform_admin");
    }

    private static String normalizeRole(String role) {
        return role.trim().toLowerCase(Locale.ROOT).replace('-', '_');
    }
}
