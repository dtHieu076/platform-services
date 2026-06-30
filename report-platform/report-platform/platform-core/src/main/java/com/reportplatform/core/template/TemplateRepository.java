package com.reportplatform.core.template;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.UUID;

public interface TemplateRepository extends JpaRepository<ReportTemplateEntity, UUID> {
    Page<ReportTemplateEntity> findAllByTenant_Id(UUID tenantId, Pageable pageable);

}
