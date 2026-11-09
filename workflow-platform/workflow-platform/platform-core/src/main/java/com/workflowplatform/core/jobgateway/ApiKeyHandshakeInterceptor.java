package com.workflowplatform.core.jobgateway;

import com.workflowplatform.core.integration.dto.ServiceContracts.AuthenticatedServiceResponse;
import com.workflowplatform.core.integration.integration.port.ServiceApiKeyAuthenticationPort;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

@Slf4j
@Component
@RequiredArgsConstructor
public class ApiKeyHandshakeInterceptor implements HandshakeInterceptor {

    public static final String ATTR_PRINCIPAL = "principal";
    private static final String HEADER_API_KEY = "X-Api-Key";
    private static final String HEADER_ENV = "X-Environment";

    private final ServiceApiKeyAuthenticationPort auth;
    private final EnvironmentResolver environments;

    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes) {

        String apiKey = request.getHeaders().getFirst(HEADER_API_KEY);
        String env = request.getHeaders().getFirst(HEADER_ENV);

        if (apiKey == null || apiKey.isBlank() || env == null || env.isBlank()) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }

        Optional<AuthenticatedServiceResponse> authenticated = auth.authenticate(apiKey.trim());
        if (authenticated.isEmpty()) {
            log.warn("ws_handshake_auth_failed reason=invalid_api_key");
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }

        UUID requestedEnv;
        try {
            requestedEnv = environments.resolve(env);
        } catch (RuntimeException e) {
            response.setStatusCode(HttpStatus.BAD_REQUEST);
            return false;
        }

        if (!Objects.equals(authenticated.get().environmentId(), requestedEnv)) {
            log.warn(
                    "ws_handshake_env_mismatch serviceId={} expected={} got={}",
                    authenticated.get().serviceId(),
                    authenticated.get().environmentId(),
                    requestedEnv);
            response.setStatusCode(HttpStatus.FORBIDDEN);
            return false;
        }

        attributes.put(ATTR_PRINCIPAL, authenticated.get());
        return true;
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception) {
        // no-op
    }
}