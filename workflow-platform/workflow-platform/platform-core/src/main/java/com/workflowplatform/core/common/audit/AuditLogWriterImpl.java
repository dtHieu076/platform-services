package com.workflowplatform.core.common.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.auditlog.AuditLogEntity;
import com.workflowplatform.core.auditlog.AuditLogRepository;
import com.workflowplatform.core.infrastructure.security.AuthContextService;
import com.workflowplatform.core.infrastructure.security.CurrentServicePrincipal;
import com.workflowplatform.core.infrastructure.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Default implementation of {@link AuditLogWriter}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditLogWriterImpl implements AuditLogWriter {

    private final AuditLogRepository auditLogRepository;
    private final AuthContextService authContextService;
    private final ObjectMapper objectMapper;

    @Override
    @SuppressWarnings("unchecked")
    public void write(UUID environmentId, String action, String resourceType, String resourceId,
            String resourceName, Object beforeState, Object afterState, String reason) {
        try {
            // Step 1: Create a new AuditLogEntity and set plain metadata fields
            AuditLogEntity entity = new AuditLogEntity();
            entity.setEnvironmentId(environmentId);
            entity.setAction(action);
            entity.setResourceType(resourceType);
            entity.setResourceId(resourceId);
            entity.setResourceName(resourceName);
            entity.setReason(reason);

            // Step 2: Establish the current instant timestamp
            entity.setCreatedAt(Instant.now());

            // Step 3: Identify and resolve the authenticated actor context
            resolveActor(entity);

            // Step 4: Map before/after state payloads into structured JSON-compatible Maps
            Map<String, Object> beforeMap = beforeState == null ? null
                    : objectMapper.convertValue(beforeState, Map.class);
            Map<String, Object> afterMap = afterState == null ? null : objectMapper.convertValue(afterState, Map.class);

            entity.setBeforeState(beforeMap);
            entity.setAfterState(afterMap);

            // Step 5: Enrich with HTTP request headers and metadata when available
            enrichRequestMetadata(entity);

            // Step 6: Save the audit record in an append-only transaction
            auditLogRepository.save(entity);
        } catch (Exception ex) {
            // Step 7: Log failure without interrupting the active business transaction
            log.error("Failed to write audit log for action [{}] on resource [{}:{}]", action, resourceType, resourceId,
                    ex);
        }
    }

    private void resolveActor(AuditLogEntity entity) {
        // Step 1: Check if the request came from an authenticated user
        Optional<CurrentUser> user = authContextService.getCurrentUser();
        if (user.isPresent()) {
            entity.setActorType("user");
            entity.setActorUserId(user.get().getId());
            return;
        }

        // Step 2: Check if the request came from an authenticated service principal
        Optional<CurrentServicePrincipal> service = authContextService.getCurrentServicePrincipal();
        if (service.isPresent()) {
            entity.setActorType("service");
            entity.setActorServiceId(service.get().getId());
            return;
        }

        // Step 3: Default to system-triggered action
        entity.setActorType("system");
    }

    private void enrichRequestMetadata(AuditLogEntity entity) {
        // Step 1: Retrieve request context attributes from the current thread
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return;
        }

        // Step 2: Capture IP address, user agent, and correlation ID directly from HTTP
        // headers
        HttpServletRequest request = attrs.getRequest();
        entity.setIpAddress(request.getRemoteAddr());
        entity.setUserAgent(request.getHeader("User-Agent"));
        entity.setRequestId(request.getHeader("X-Request-Id"));
    }
}