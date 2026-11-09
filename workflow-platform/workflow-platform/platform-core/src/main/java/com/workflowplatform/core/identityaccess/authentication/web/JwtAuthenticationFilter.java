package com.workflowplatform.core.identityaccess.authentication.web;

import com.workflowplatform.core.platform.security.context.SecurityContextActorWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtRequestAuthenticationResolver resolver;
    private final SecurityContextActorWriter contextWriter;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String authorization = request.getHeader(AUTHORIZATION_HEADER);

        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String rawToken = authorization.substring(BEARER_PREFIX.length()).trim();

        if (rawToken.isEmpty()) {
            contextWriter.clear();
            filterChain.doFilter(request, response);
            return;
        }

        try {
            resolver.resolve(rawToken).ifPresentOrElse(contextWriter::write, contextWriter::clear);
        } catch (RuntimeException exception) {
            contextWriter.clear();
        }

        filterChain.doFilter(request, response);
    }
}