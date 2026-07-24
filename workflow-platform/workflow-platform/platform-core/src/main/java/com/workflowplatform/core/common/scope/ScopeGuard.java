package com.workflowplatform.core.common.scope;

import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * Reusable team-scope filtering helper used by every feature's list/getById
 * per the permission tables in the API spec (Â§9.2 / Â§10.3):
 * "owner_team_id IN (user.team_ids) unless caller is platform_admin".
 *
 * This class never touches HTTP or persistence directly â€” it only answers
 * yes/no questions and throws BusinessException(ACCESS_DENIED) when a
 * single-resource check fails, so services can call it and move on.
 */
@Component
public class ScopeGuard {

    /**
     * Returns true if the caller may see/operate on a resource owned by
     * the given team â€” either because they are platform_admin, or because
     * the team is inside their granted scope.
     */
    public boolean isInScope(ScopedPrincipal principal, UUID ownerTeamId) {
        // Step 1: platform_admin always has full access
        if (principal.isPlatformAdmin()) {
            return true;
        }
        // Step 2: otherwise the resource's owner team must be within the caller's scope
        return ownerTeamId != null && principal.getTeamIds().contains(ownerTeamId);
    }

    /**
     * Same check as {@link #isInScope}, but throws ACCESS_DENIED instead
     * of returning false. Use this on single-resource endpoints
     * (getById, update, delete...) right after loading the entity.
     */
    public void assertInScope(ScopedPrincipal principal, UUID ownerTeamId) {
        if (!isInScope(principal, ownerTeamId)) {
            throw BusinessException.of(ErrorCode.ACCESS_DENIED,
                    "You do not have access to this resource's owning team");
        }
    }

    /**
     * Returns the set of team ids a list query should filter by.
     * Returns null for platform_admin, meaning "no filter â€” show everything".
     * Callers must treat a null return as "skip the WHERE owner_team_id IN (...) clause".
     */
    public Set<UUID> resolveTeamFilter(ScopedPrincipal principal) {
        // Step 1: platform_admin sees every team â€” no filter needed
        if (principal.isPlatformAdmin()) {
            return null;
        }
        // Step 2: everyone else is restricted to their granted team scopes
        return principal.getTeamIds();
    }
}
