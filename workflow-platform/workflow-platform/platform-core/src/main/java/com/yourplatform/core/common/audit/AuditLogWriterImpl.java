package com.yourplatform.core.common.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yourplatform.core.auditlog.AuditLogEntity;
import com.yourplatform.core.auditlog.AuditLogRepository;
import com.yourplatform.core.infrastructure.security.AuthContextService;
import com.yourplatform.core.infrastructure.security.CurrentServicePrincipal;
import com.yourplatform.core.infrastructure.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Default implementation of {@link AuditLogWriter}. Resolves the current
 * caller (user or service) via {@link AuthContextService}, serializes
 * before/after state to JSON, and persists a single append-only row.
 * Failures to write audit logs are logged but never block the business
 * operation that triggered them (audit logging must be best-effort-durable,
 * not a hard dependency of the main transaction outcome).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditLogWriterImpl implements AuditLogWriter {

    private final AuditLogRepository auditLogRepository;
    private final AuthContextService authContextService;
    private final ObjectMapper objectMapper;

    @Override
    public void write(UUID environmentId, String action, String resourceType, String resourceId,
                       String resourceName, Object beforeState, Object afterState, String reason) {
        try {
            // Step 1: build the entity with fixed action metadata
            AuditLogEntity entity = new AuditLogEntity();
            entity.setEnvironmentId(environmentId);
            entity.setAction(action);
            entity.setResourceType(resourceType);
            entity.setResourceId(resourceId);
            entity.setResourceName(resourceName);
            entity.setReason(reason);
            entity.setCreatedAt(OffsetDateTime.now());

            // Step 2: resolve actor (user or service) from the security context
            resolveActor(entity);

            // Step 3: serialize before/after snapshots to JSON, tolerating null values
            entity.setBeforeState(beforeState == null ? null : objectMapper.writeValueAsString(beforeState));
            entity.setAfterState(afterState == null ? null : objectMapper.writeValueAsString(afterState));

            // Step 4: enrich with request metadata (ip, user agent, correlation id) when available
            enrichRequestMetadata(entity);

            // Step 5: persist — audit_logs is append-only, never updated afterwards
            auditLogRepository.save(entity);
        } catch (Exception ex) {
            // Step 6: never let audit failures break the calling business transaction
            log.error("Failed to write audit log for action [{}] on resource [{}:{}]", action, resourceType, resourceId, ex);
        }
    }

    private void resolveActor(AuditLogEntity entity) {
        Optional<CurrentUser> user = authContextService.getCurrentUser();
        if (user.isPresent()) {
            entity.setActorType("user");
            entity.setActorUserId(user.get().getId());
            return;
        }
        Optional<CurrentServicePrincipal> service = authContextService.getCurrentServicePrincipal();
        if (service.isPresent()) {
            entity.setActorType("service");
            entity.setActorServiceId(service.get().getId());
            return;
        }
        entity.setActorType("system");
    }

    private void enrichRequestMetadata(AuditLogEntity entity) {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return;
        }
        HttpServletRequest request = attrs.getRequest();
        entity.setIpAddress(request.getRemoteAddr());
        entity.setUserAgent(request.getHeader("User-Agent"));
        entity.setRequestId(request.getHeader("X-Request-Id"));
    }
}
