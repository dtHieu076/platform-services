package com.yourplatform.core.auditlog;

import com.yourplatform.core.auditlog.dto.AuditLogResponse;
import com.yourplatform.core.common.environment.EnvironmentResolver;
import com.yourplatform.core.common.response.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Implements UC-51, read-only access to the append-only audit_logs table. */
@Service
@RequiredArgsConstructor
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final EnvironmentResolver environmentResolver;

    @Override
    public PageResponse<AuditLogResponse> list(String environment, Integer page, Integer pageSize, UUID actorUserId,
                                                String action, String resourceType, OffsetDateTime createdAfter,
                                                OffsetDateTime createdBefore) {
        // Step 1: resolve environment
        UUID environmentId = environmentResolver.resolve(environment);

        // Step 2: build the dynamic filter specification
        Specification<AuditLogEntity> spec = (root, query, cb) -> cb.equal(root.get("environmentId"), environmentId);
        if (actorUserId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("actorUserId"), actorUserId));
        }
        if (action != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("action"), action));
        }
        if (resourceType != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("resourceType"), resourceType));
        }
        if (createdAfter != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), createdAfter));
        }
        if (createdBefore != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("createdAt"), createdBefore));
        }

        // Step 3: execute newest-first and map to the response DTO
        var pageResult = auditLogRepository.findAll(spec, PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "createdAt")));
        return PageResponse.fromPage(pageResult, auditLogRepository::toResponse);
    }
}
