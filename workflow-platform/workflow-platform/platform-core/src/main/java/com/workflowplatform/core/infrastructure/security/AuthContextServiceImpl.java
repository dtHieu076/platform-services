package com.workflowplatform.core.infrastructure.security;

import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Default implementation of {@link AuthContextService} backed by
 * {@link SecurityContextHolder}. Both filters in this package set the
 * principal object to either a {@link CurrentUser} or a
 * {@link CurrentServicePrincipal}; this class simply inspects the type.
 */
@Component
public class AuthContextServiceImpl implements AuthContextService {

    @Override
    public Optional<CurrentUser> getCurrentUser() {
        // Step 1: read the current Authentication from the security context
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        // Step 2: return the principal only if it is a CurrentUser instance
        if (authentication != null && authentication.getPrincipal() instanceof CurrentUser user) {
            return Optional.of(user);
        }
        return Optional.empty();
    }

    @Override
    public Optional<CurrentServicePrincipal> getCurrentServicePrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof CurrentServicePrincipal service) {
            return Optional.of(service);
        }
        return Optional.empty();
    }

    @Override
    public CurrentUser requireCurrentUser() {
        return getCurrentUser().orElseThrow(() -> BusinessException.of(ErrorCode.UNAUTHENTICATED, "No authenticated AdminUI user"));
    }

    @Override
    public CurrentServicePrincipal requireCurrentServicePrincipal() {
        return getCurrentServicePrincipal().orElseThrow(() -> BusinessException.of(ErrorCode.UNAUTHENTICATED, "No authenticated service principal"));
    }
}
