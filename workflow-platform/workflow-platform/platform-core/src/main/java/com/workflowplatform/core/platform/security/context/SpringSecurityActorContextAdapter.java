package com.workflowplatform.core.platform.security.context;

import java.util.Optional;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;

/**
 * Adapter triển khai ActorContextPort, chịu trách nhiệm đọc (trích xuất) 
 * đối tượng ActorPrincipal từ SecurityContextHolder của Spring Security.
 */
public final class SpringSecurityActorContextAdapter implements ActorContextPort {

    @Override
    public Optional<ActorPrincipal> findCurrentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        // Bỏ qua nếu chưa đăng nhập, không có dữ liệu xác thực, hoặc là người dùng ẩn danh (Anonymous)
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }

        Object principal = authentication.getPrincipal();

        return principal instanceof ActorPrincipal actor
                ? Optional.of(actor)
                : Optional.empty();
    }
}