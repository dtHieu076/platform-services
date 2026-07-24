package com.workflowplatform.core.common.scope;

import java.util.Set;
import java.util.UUID;

/**
 * Minimal contract that ScopeGuard needs from the current caller.
 * Both CurrentUser (JWT / AdminUI) and CurrentServicePrincipal (API key)
 * implement this so ScopeGuard stays decoupled from the security layer.
 */
public interface ScopedPrincipal {

    UUID getId();

    /** True for platform_admin â€” bypasses every team-scope filter. */
    boolean isPlatformAdmin();

    /** Team ids the caller is allowed to see/operate on. */
    Set<UUID> getTeamIds();
}
