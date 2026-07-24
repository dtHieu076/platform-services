package com.reportplatform.core.security.filter;

import com.reportplatform.core.consumer.application.command.AuthenticateConsumerCommand;
import com.reportplatform.core.consumer.application.port.in.AuthenticateConsumerUseCase;
import com.reportplatform.core.consumer.application.view.AuthenticatedConsumerView;
import com.reportplatform.core.provider.application.command.AuthenticateProviderCommand;
import com.reportplatform.core.provider.application.port.in.AuthenticateProviderUseCase;
import com.reportplatform.core.provider.application.view.AuthenticatedProviderView;
import com.reportplatform.core.security.model.AuthenticatedTenant;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Xác thực API key qua use case của feature consumer/provider (driving
 * adapter).
 * Việc hash + verify + check ACTIVE nằm TRONG use case — filter chỉ set
 * SecurityContext.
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
            // API key sai / inactive → proceed stateless, security chain từ chối sau.
        }

        filterChain.doFilter(request, response);
    }

    private void authenticate(AuthenticatedTenant principal, HttpServletRequest request) {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                principal, null, principal.getAuthorities());
        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
