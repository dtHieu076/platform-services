package com.reportplatform.core.consumer;

import com.reportplatform.core.auditlog.AuditLogService;
import com.reportplatform.core.common.exception.BusinessException;
import com.reportplatform.core.consumer.dto.ConsumerRegistrationResponse;
import com.reportplatform.core.consumer.dto.RegisterConsumerRequest;
import com.reportplatform.core.infrastructure.security.ApiKeyGenerator;
import com.reportplatform.core.infrastructure.security.HashService;
import com.reportplatform.core.provider.dto.ApiKeyIssuedResponse;
import com.reportplatform.core.tenant.TenantEntity;
import com.reportplatform.core.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ConsumerService {

    private final ConsumerRepository consumerRepository;
    private final TenantRepository tenantRepository;
    private final AuditLogService auditLogService;
    private final HashService hashService;
    private final ApiKeyGenerator apiKeyGenerator;

    /**
     * FUNCTION: registerConsumer(RegisterConsumerRequest request)
     *
     * STEPS:
     * 1. Find TenantEntity by request.tenantId -> if absent, throw
     * BusinessException(CONS_001, 404)
     * 2. Generate raw API key via apiKeyGenerator.generate(); extract prefix =
     * first 12 chars
     * 3. Hash raw key via hashService.hash(rawKey)
     * 4. Build and save ConsumerRegistrationEntity (tenant, apiKeyHash,
     * apiKeyPrefix,
     * rate limits from request, status=ACTIVE)
     * 5. Record audit log: actorType=ADMIN, action="CONSUMER_REGISTERED",
     * targetEntityType="consumer", targetEntityId=saved.id
     * 6. Return ConsumerRegistrationResponse with rawKey in apiKey field
     *
     * NOTE: a tenant may have multiple ACTIVE consumers — no uniqueness check
     * here by design (confirmed).
     *
     * EXCEPTIONS:
     * - CONS_001: Tenant not found (404 NOT_FOUND)
     */
    @Transactional
    public ConsumerRegistrationResponse registerConsumer(RegisterConsumerRequest request) {
        TenantEntity tenant = tenantRepository.findById(request.getTenantId())
                .orElseThrow(() -> new BusinessException(
                        "CONS_001",
                        "Tenant not found: " + request.getTenantId(),
                        HttpStatus.NOT_FOUND));

        String rawKey = apiKeyGenerator.generate();
        String prefix = rawKey.substring(0, 12);
        String hash = hashService.hash(rawKey);

        ConsumerRegistrationEntity entity = ConsumerRegistrationEntity.builder()
                .tenant(tenant)
                .apiKeyHash(hash)
                .apiKeyPrefix(prefix)
                .requestRateLimitPerMin(request.getRequestRateLimitPerMin())
                .maxConcurrentJobs(request.getMaxConcurrentJobs())
                .maxJobsPerDay(request.getMaxJobsPerDay())
                .status(ConsumerRegistrationEntity.ConsumerStatus.ACTIVE)
                .build();

        ConsumerRegistrationEntity saved = consumerRepository.save(entity);

        auditLogService.recordSuccess(
                tenant.getId(),
                com.reportplatform.core.auditlog.AuditLogEntity.ActorType.ADMIN,
                null,
                "CONSUMER_REGISTERED",
                "consumer",
                saved.getId());

        return ConsumerRegistrationResponse.builder()
                .id(saved.getId())
                .tenantId(tenant.getId())
                .apiKey(rawKey)
                .apiKeyPrefix(prefix)
                .status(saved.getStatus())
                .createdAt(saved.getCreatedAt())
                .build();
    }

    /**
     * FUNCTION: regenerateKey(UUID consumerId)
     *
     * STEPS:
     * 1. Find ConsumerRegistrationEntity by consumerId -> if absent, throw
     * BusinessException(CONS_002, 404)
     * 2. Check entity.status != REVOKED -> if REVOKED, throw
     * BusinessException(CONS_005, 409)
     * 3. Generate new raw API key; extract new prefix
     * 4. Hash new raw key
     * 5. Update entity: apiKeyHash, apiKeyPrefix; save
     * 6. Record audit log: action="CONSUMER_KEY_REGENERATED", actorType=ADMIN,
     * targetEntityType="consumer", targetEntityId=consumerId
     * 7. Return ApiKeyIssuedResponse with new raw key
     *
     * EXCEPTIONS:
     * - CONS_002: Consumer not found (404 NOT_FOUND)
     * - CONS_005: Cannot regenerate key for a REVOKED consumer (409 CONFLICT)
     */
    @Transactional
    public ApiKeyIssuedResponse regenerateKey(UUID consumerId) {
        ConsumerRegistrationEntity entity = consumerRepository.findById(consumerId)
                .orElseThrow(() -> new BusinessException(
                        "CONS_002",
                        "Consumer not found: " + consumerId,
                        HttpStatus.NOT_FOUND));

        if (entity.getStatus() == ConsumerRegistrationEntity.ConsumerStatus.REVOKED) {
            throw new BusinessException(
                    "CONS_005",
                    "Cannot regenerate key for a revoked consumer: " + consumerId,
                    HttpStatus.CONFLICT);
        }

        String rawKey = apiKeyGenerator.generate();
        String prefix = rawKey.substring(0, 12);
        String hash = hashService.hash(rawKey);

        entity.setApiKeyHash(hash);
        entity.setApiKeyPrefix(prefix);
        consumerRepository.save(entity);

        auditLogService.recordSuccess(
                entity.getTenant().getId(),
                com.reportplatform.core.auditlog.AuditLogEntity.ActorType.ADMIN,
                null,
                "CONSUMER_KEY_REGENERATED",
                "consumer",
                consumerId);

        return ApiKeyIssuedResponse.builder()
                .apiKey(rawKey)
                .apiKeyPrefix(prefix)
                .build();
    }
}

/*
 * Các điểm cần bạn lưu ý / xác nhận:
 * 
 * 1. 3 dependency mới bỏ comment: AuditLogService, HashService, ApiKeyGenerator
 * —
 * đều thuộc infrastructure/security/ hoặc auditlog/. AuditLogService đã code
 * xong (lượt trước). HashService và ApiKeyGenerator vẫn đang là file rỗng (theo
 * ARCHITECTURE.md) — cần code chúng trước khi ConsumerService compile chạy thật
 * được. Mình chưa tạo 2 class này — bạn có muốn mình code luôn
 * HashService/ApiKeyGenerator (interface tối thiểu) ngay bây giờ, hay để lại
 * làm riêng theo package infrastructure?
 * 
 * 2. CONS_005 là error code mới, không có trong spec gốc — cần bạn nhớ thêm vào
 * bảng tra cứu lỗi tổng (nếu hệ thống có file enum/constants liệt kê toàn bộ
 * errorCode).
 * 
 * 3. auditLogService.recordSuccess(...) với actorId = null — vì
 * AdminUserService/Controller hiện chưa truyền thông tin admin nào đang thực
 * hiện hành động (không có SecurityContext lấy current admin). Đây là điểm tạm
 * thời — khi AdminJwtAuthFilter hoàn thiện, nên truyền actorId = id của admin
 * đang đăng nhập thay vì null. Mình đánh dấu đây là TODO ngầm, bạn có muốn ghi
 * // TODO rõ trong code không?
 * 
 * 4. prefix = rawKey.substring(0, 12) — giả định apiKeyGenerator.generate()
 * luôn
 * trả về chuỗi ≥ 12 ký tự (theo đề xuất Q2 trong spec: tối thiểu 32 ký tự). Nếu
 * HashService/ApiKeyGenerator code sau này trả về chuỗi ngắn hơn, dòng này sẽ
 * throw StringIndexOutOfBoundsException.
 */