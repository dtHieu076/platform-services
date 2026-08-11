// platform-core/src/main/java/com/reportplatform/core/security/filter/ApiKeyAuthFilter.java
package com.reportplatform.core.security.filter;

import com.reportplatform.core.consumer.application.command.AuthenticateConsumerCommand;
import com.reportplatform.core.consumer.application.port.in.AuthenticateConsumerUseCase;
import com.reportplatform.core.consumer.application.view.AuthenticatedConsumerView;
import com.reportplatform.core.provider.application.command.AuthenticateProviderCommand;
import com.reportplatform.core.provider.application.port.in.AuthenticateProviderUseCase;
import com.reportplatform.core.provider.application.view.AuthenticatedProviderView;
import com.reportplatform.core.security.model.AuthenticatedTenant;
import com.reportplatform.core.shared.domain.exception.ForbiddenException;
import com.reportplatform.core.shared.domain.exception.UnauthorizedException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/*
US-03 — Xác thực request tại entrypoint
*/
@Component
@RequiredArgsConstructor
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    private final AuthenticateConsumerUseCase authenticateConsumerUseCase;
    private final AuthenticateProviderUseCase authenticateProviderUseCase;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String url = request.getRequestURI();
        String apiKey = request.getHeader("X-Api-Key");

        if (apiKey == null) {
            String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (authHeader != null && authHeader.startsWith("ApiKey ")) {
                apiKey = authHeader.substring(7);
            }
        }

        // us03-ac5: Thiếu header Authorization
        if (apiKey == null || apiKey.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            if (url.startsWith("/api/v1/reports")) {
                AuthenticatedConsumerView v = authenticateConsumerUseCase
                        .execute(new AuthenticateConsumerCommand(apiKey));
                authenticate(new AuthenticatedTenant(v.tenantId(), v.consumerCode(), "CONSUMER"), request);
            } else if (url.startsWith("/api/v1/provider")) {
                AuthenticatedProviderView v = authenticateProviderUseCase
                        .execute(new AuthenticateProviderCommand(apiKey));
                authenticate(new AuthenticatedTenant(v.tenantId(), v.providerCode(), "PROVIDER"), request);
            }
        } catch (RuntimeException ex) {
            // Marker interface → phân loại bằng instanceof (không catch trực tiếp được).
            if (ex instanceof ForbiddenException fe) {
                // Đã xác thực danh tính nhưng bị chặn (tenant SUSPENDED) → 403 tường minh.
                writeError(response, HttpStatus.FORBIDDEN, fe.errorCode(),
                        "Tenant đang bị khóa hoặc không hoạt động");
                return;
            }
            if (ex instanceof UnauthorizedException) {
                // key sai/inactive → để chain trả 401 (không set context).
                filterChain.doFilter(request, response);
                return;
            }
            // Lỗi hệ thống (DB down, ...) → KHÔNG nuốt, ném tiếp → 500.
            throw ex;
        }

        filterChain.doFilter(request, response);
    }

    private void authenticate(AuthenticatedTenant principal, HttpServletRequest request) {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                principal, null, principal.getAuthorities());
        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String code, String message)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        String body = "{\"success\":false,\"error\":{\"code\":\"" + code
                + "\",\"message\":\"" + message + "\"}}";
        response.getWriter().write(body);
    }
}