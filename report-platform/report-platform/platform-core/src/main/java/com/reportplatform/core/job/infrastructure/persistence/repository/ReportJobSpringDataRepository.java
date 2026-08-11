package com.reportplatform.core.job.infrastructure.persistence.repository;

import com.reportplatform.core.job.infrastructure.persistence.entity.ReportJobJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.UUID;

public interface ReportJobSpringDataRepository extends JpaRepository<ReportJobJpaEntity, UUID> {
    long countByTenantIdAndStatusIn(UUID tenantId, Collection<String> statuses);

    /** US-047 S5: số job lịch sử tham chiếu templateId (chặn xoá cứng để bảo toàn truy vết). */
    long countByTemplateId(UUID templateId);
}
