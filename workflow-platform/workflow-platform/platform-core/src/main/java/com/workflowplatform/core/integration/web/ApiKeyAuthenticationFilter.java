package com.workflowplatform.core.integration.web;

import com.workflowplatform.core.integration.integration.port.ServiceApiKeyAuthenticationPort;
import com.workflowplatform.core.platform.security.context.SecurityContextActorWriter;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    private static final String HEADER_API_KEY = "X-Api-Key";
    private static final String HEADER_ENV = "X-Environment";

    private final ServiceApiKeyAuthenticationPort authenticationPort;
    private final EnvironmentResolver environmentResolver;
    private final ActorContextPort actorContext;
    private final SecurityContextActorWriter contextWriter;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        if (actorContext.findCurrentActor().isPresent()) {
            chain.doFilter(request, response);
            return;
        }

        String apiKey = request.getHeader(HEADER_API_KEY);
        if (apiKey == null || apiKey.isBlank()) {
            chain.doFilter(request, response);
            return;
        }

        String envName = request.getHeader(HEADER_ENV);
        if (envName == null || envName.isBlank()) {
            chain.doFilter(request, response);
            return;
        }

        try {
            UUID requestedEnvId = environmentResolver.resolve(envName);

            authenticationPort
                    .authenticate(apiKey.trim())
                    .filter(svc -> requestedEnvId.equals(svc.environmentId()))
                    .ifPresentOrElse(
                            svc -> {
                                ActorPrincipal principal = ActorPrincipal.service(
                                        svc.serviceId(),
                                        svc.environmentId(),
                                        svc.organizationId(),
                                        Set.of());
                                contextWriter.write(principal);
                            },
                            contextWriter::clear);
        } catch (RuntimeException ex) {
            contextWriter.clear();
        }

        chain.doFilter(request, response);
    }
}