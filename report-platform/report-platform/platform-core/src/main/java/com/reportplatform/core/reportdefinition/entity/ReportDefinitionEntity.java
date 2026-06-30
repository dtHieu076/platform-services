package com.reportplatform.core.reportdefinition.entity;

import java.util.UUID;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.tenant.TenantEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "report_definition")
public class ReportDefinitionEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private TenantEntity tenant;

    @Column(name = "report_code", length = 128, nullable = false)
    private String reportCode;

    @Column(name = "current_active_version_id")
    private UUID currentActiveVersionId;

    @Column(name = "status", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private ReportDefinitionStatus status;

    public enum ReportDefinitionStatus {
        ACTIVE, INACTIVE
    }
}
