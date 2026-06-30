package com.reportplatform.core.auditlog;

import com.reportplatform.core.auditlog.dto.AuditLogResponse;
import com.reportplatform.core.common.response.PageResponse;
import com.reportplatform.core.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final TenantRepository tenantRepository;

    @Transactional
    public void record(UUID tenantId, AuditLogEntity.ActorType actorType, String actorId,
            String action, String targetEntityType, UUID targetEntityId,
            String detail, AuditLogEntity.AuditResult result) {
        try {
            // Step 1: Construct audit log entity
            AuditLogEntity entity = AuditLogEntity.builder()
                    .tenant(tenantId != null ? tenantRepository.getReferenceById(tenantId) : null)
                    .actorType(actorType)
                    .actorId(actorId)
                    .action(action)
                    .targetEntityType(targetEntityType)
                    .targetEntityId(targetEntityId)
                    .detail(detail)
                    .result(result)
                    .build();

            // Step 2: Persist audit record safely
            auditLogRepository.save(entity);
        } catch (Exception e) {
            // Swallowing log failures to ensure that main business flows do not break
            log.error("Failed to persist audit log for action: " + action, e);
        }
    }

    public void recordSuccess(UUID tenantId, AuditLogEntity.ActorType actorType, String actorId,
            String action, String targetEntityType, UUID targetEntityId) {
        record(tenantId, actorType, actorId, action, targetEntityType, targetEntityId,
                null, AuditLogEntity.AuditResult.SUCCESS);
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> queryAuditLog(UUID tenantId, String action,
            AuditLogEntity.ActorType actorType,
            Instant from, Instant to,
            int page, int pageSize) {
        // Step 1: Construct pageable details
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        // Step 2: Query database with filters
        Page<AuditLogEntity> resultPage = auditLogRepository.findWithFilters(
                tenantId, action, actorType, from, to, pageable);

        // Step 3: Map to response layout & Step 4: Return paged results
        return PageResponse.<AuditLogResponse>builder()
                .items(resultPage.getContent().stream().map(this::toResponse).collect(Collectors.toList()))
                .page(resultPage.getNumber())
                .pageSize(resultPage.getSize())
                .totalItems(resultPage.getTotalElements())
                .build();
    }

    private AuditLogResponse toResponse(AuditLogEntity entity) {
        return AuditLogResponse.builder()
                .id(entity.getId())
                .tenantId(entity.getTenant() != null ? entity.getTenant().getId() : null)
                .actorType(entity.getActorType())
                .actorId(entity.getActorId())
                .action(entity.getAction())
                .targetEntityType(entity.getTargetEntityType())
                .targetEntityId(entity.getTargetEntityId())
                .result(entity.getResult())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}