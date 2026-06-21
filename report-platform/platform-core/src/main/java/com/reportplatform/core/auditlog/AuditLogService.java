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

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final TenantRepository tenantRepository;

    /**
     * FUNCTION: record(tenantId, actorType, actorId, action, targetEntityType,
     * targetEntityId, detail, result)
     *
     * STEPS:
     * 1. Resolve TenantEntity reference — if tenantId non-null, build a proxy
     * reference via tenantRepository.getReferenceById(tenantId) (id-only proxy, no
     * SELECT)
     * 2. Build AuditLogEntity via builder with all provided fields
     * 3. Persist via auditLogRepository.save(); wrap in try-catch, log error on
     * failure, never rethrow
     *
     * EXCEPTIONS:
     * - No BusinessException thrown — record() must never fail the calling flow
     */
    @Transactional
    public void record(UUID tenantId, AuditLogEntity.ActorType actorType, String actorId,
            String action, String targetEntityType, UUID targetEntityId,
            String detail, AuditLogEntity.AuditResult result) {
        try {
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

            auditLogRepository.save(entity);
        } catch (Exception e) {
            // Fire-and-forget: an audit log failure must never break the calling business
            // flow.
            log.error("Failed to persist audit log [action={}, actorType={}, actorId={}]",
                    action, actorType, actorId, e);
        }
    }

    /**
     * FUNCTION: recordSuccess(tenantId, actorType, actorId, action,
     * targetEntityType, targetEntityId)
     *
     * STEPS:
     * 1. Delegate to record() with result = AuditResult.SUCCESS and detail = null
     */
    public void recordSuccess(UUID tenantId, AuditLogEntity.ActorType actorType, String actorId,
            String action, String targetEntityType, UUID targetEntityId) {
        record(tenantId, actorType, actorId, action, targetEntityType, targetEntityId,
                null, AuditLogEntity.AuditResult.SUCCESS);
    }

    /**
     * FUNCTION: queryAuditLog(tenantId, action, actorType, from, to, page,
     * pageSize)
     *
     * STEPS:
     * 1. Build Pageable from page + pageSize, ordered by createdAt DESC
     * 2. Call auditLogRepository.findWithFilters() with all filter params
     * 3. Map each AuditLogEntity -> AuditLogResponse (tenantId from
     * entity.getTenant(),
     * null-safe; detail field intentionally excluded — internal/sensitive)
     * 4. Wrap result in PageResponse<AuditLogResponse>
     *
     * EXCEPTIONS:
     * - No BusinessException — all filters optional, empty result is valid
     */
    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> queryAuditLog(UUID tenantId, String action,
            AuditLogEntity.ActorType actorType,
            Instant from, Instant to,
            int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<AuditLogEntity> result = auditLogRepository.findWithFilters(
                tenantId, action, actorType, from, to, pageable);

        Page<AuditLogResponse> mapped = result.map(this::toResponse);

        return PageResponse.<AuditLogResponse>builder()
                .items(mapped.getContent())
                .page(mapped.getNumber())
                .pageSize(mapped.getSize())
                .totalItems(mapped.getTotalElements())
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

/*
 * Các điểm cần bạn lưu ý / xác nhận:
 * 
 * Dùng LEFT JOIN FETCH (không phải JOIN FETCH thường) — vì tenant có thể null
 * (log của actor SYSTEM). Dùng inner JOIN FETCH sẽ loại bỏ hết các bản ghi
 * không có tenant khỏi kết quả, gây mất dữ liệu. Đây là điểm tôi tự suy luận
 * thêm ngoài spec gốc — bạn kiểm tra lại logic này có đúng ý không.
 * 
 * @Transactional thêm vào record() — code gốc trong file đã sẵn @Transactional
 * (giữ nguyên). queryAuditLog() mình thêm @Transactional(readOnly = true) dù
 * không bắt buộc nữa khi đã JOIN FETCH (vì không còn lazy-load runtime), nhưng
 * vẫn giữ để minh thị đây là thao tác đọc — không ảnh hưởng gì, có thể bỏ nếu
 * bạn muốn tối giản.
 * TenantRepository — mình giả định nó có sẵn JpaRepository<TenantEntity, UUID>
 * (kế thừa sẵn getReferenceById()), nằm ở
 * com.reportplatform.core.tenant.TenantRepository. Chưa thấy file thật của nó
 * trong repomix lần này — nếu khác package hoặc tên, báo lại để sửa import.
 * PageResponse — mình dùng .builder() với 4 field theo đúng mô tả ở
 * ARCHITECTURE.md mục 4 (items, page, pageSize, totalItems). Nếu PageResponse
 * thật của bạn không dùng Lombok @Builder hoặc tên field khác, cần chỉnh lại
 * constructor call.
 */