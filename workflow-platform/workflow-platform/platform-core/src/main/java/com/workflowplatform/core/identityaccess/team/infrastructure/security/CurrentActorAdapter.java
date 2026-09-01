package com.workflowplatform.core.identityaccess.team.infrastructure.security;

import com.workflowplatform.core.identityaccess.team.application.port.out.CurrentActorPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import java.util.UUID;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentActorAdapter implements CurrentActorPort {

    @Override
    public UUID currentActorId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }

        if (auth.getPrincipal() instanceof ActorPrincipal principal) {
            return principal.id();
        }

        return null;
    }
}
