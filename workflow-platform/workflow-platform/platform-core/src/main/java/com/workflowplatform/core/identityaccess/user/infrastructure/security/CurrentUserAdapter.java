package com.workflowplatform.core.identityaccess.user.infrastructure.security;

import com.workflowplatform.core.identityaccess.user.application.port.out.CurrentUserPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;

import java.util.Set;
import java.util.UUID;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Adapter triển khai CurrentUserPort, chịu trách nhiệm truy xuất thông tin 
 * của người dùng (User Actor) đang đăng nhập trong luồng xử lý hiện tại.
 */
public final class CurrentUserAdapter implements CurrentUserPort {

    @Override
    public UUID currentUserId() {
        return requireUserActor().actorId();
    }

    @Override
    public Set<String> currentRoles() {
        return requireUserActor().roles();
    }

    private ActorPrincipal requireUserActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new IllegalStateException("UNAUTHENTICATED");
        }

        Object principal = authentication.getPrincipal();

        if (!(principal instanceof ActorPrincipal actor)) {
            throw new IllegalStateException("ACTOR_PRINCIPAL_REQUIRED");
        }

        if (!actor.isUser()) {
            throw new IllegalStateException("CURRENT_ACTOR_IS_NOT_USER");
        }

        return actor;
    }
}