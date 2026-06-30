// Path: report-platform/platform-core/src/main/java/com/reportplatform/core/consumer/ConsumerRepository.java

package com.reportplatform.core.consumer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

public interface ConsumerRepository extends JpaRepository<ConsumerRegistrationEntity, UUID> {

    // Thực hiện JOIN FETCH kiểm tra Tenant phải hoạt động (ACTIVE) cùng lúc [1]
    @Query("SELECT c FROM ConsumerRegistrationEntity c JOIN FETCH c.tenant t " +
            "WHERE c.apiKeyHash = :hash " +
            "AND c.status = com.reportplatform.core.consumer.ConsumerRegistrationEntity.ConsumerStatus.ACTIVE " +
            "AND t.status = com.reportplatform.core.tenant.TenantEntity.TenantStatus.ACTIVE")
    Optional<ConsumerRegistrationEntity> findByApiKeyHashAndActive(@Param("hash") String apiKeyHash);

    @Query("SELECT c FROM ConsumerRegistrationEntity c WHERE c.tenant.id = :tenantId AND c.status = 'ACTIVE'")
    Optional<ConsumerRegistrationEntity> findActiveByTenantId(@Param("tenantId") UUID tenantId);
}