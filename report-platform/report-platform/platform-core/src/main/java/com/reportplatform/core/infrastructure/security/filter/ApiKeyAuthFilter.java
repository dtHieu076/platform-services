package com.reportplatform.core.infrastructure.security.filter;

import com.reportplatform.core.consumer.ConsumerRegistrationEntity;
import com.reportplatform.core.consumer.ConsumerRepository;
import com.reportplatform.core.infrastructure.security.model.AuthenticatedTenant;
import com.reportplatform.core.infrastructure.security.util.HashService;
import com.reportplatform.core.provider.ProviderRegistrationEntity;
import com.reportplatform.core.provider.ProviderRepository;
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

@Component
@RequiredArgsConstructor
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    private final ConsumerRepository consumerRepository;
    private final ProviderRepository providerRepository;
    private final HashService hashService;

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

        String hashedKey = hashService.hash(apiKey);

        if (url.startsWith("/api/v1/reports")) {
            // Consumer Authentication
            ConsumerRegistrationEntity consumer = consumerRepository.findByApiKeyHashAndActive(hashedKey).orElse(null);
            if (consumer != null && consumer.getStatus() == ConsumerRegistrationEntity.ConsumerStatus.ACTIVE) {
                AuthenticatedTenant principal = new AuthenticatedTenant(consumer.getTenant(), consumer.getApiKeyPrefix(), "CONSUMER");
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                        principal, null, principal.getAuthorities());
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        } else if (url.startsWith("/api/v1/provider")) {
            // Provider Authentication
            ProviderRegistrationEntity provider = providerRepository.findByApiKeyHashAndActive(hashedKey).orElse(null);
            if (provider != null && provider.getStatus() == ProviderRegistrationEntity.ProviderStatus.ACTIVE) {
                AuthenticatedTenant principal = new AuthenticatedTenant(provider.getTenant(), provider.getApiKeyPrefix(), "PROVIDER");
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                        principal, null, principal.getAuthorities());
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }

        filterChain.doFilter(request, response);
    }
}
