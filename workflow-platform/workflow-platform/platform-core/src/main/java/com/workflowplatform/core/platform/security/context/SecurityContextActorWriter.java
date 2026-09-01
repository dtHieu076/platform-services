package com.workflowplatform.core.platform.security.context;

import java.util.List;
import java.util.Objects;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import com.workflowplatform.core.shared.application.security.ActorPrincipal;

/*
* Lớp chịu trách nhiệm ghi hoặc xóa thông tin ActorPrincipal trong SecurityContextHolder của Spring Security.
*/
public final class SecurityContextActorWriter {

    public void write(ActorPrincipal principal) {
        ActorPrincipal requiredPrincipal = Objects.requireNonNull(principal, "principal");

        // Đóng gói ActorPrincipal thành thẻ xác thực (Authentication Token)
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                requiredPrincipal,
                null,
                List.of()
        );

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);
    }

    public void clear() {
        SecurityContextHolder.clearContext();
    }
}