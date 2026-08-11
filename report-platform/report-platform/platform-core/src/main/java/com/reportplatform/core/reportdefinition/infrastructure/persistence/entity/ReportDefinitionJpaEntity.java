package com.reportplatform.core.reportdefinition.infrastructure.persistence.entity;

import com.reportplatform.core.platform.persistence.BaseJpaEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "report_definition",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_reportdef_tenant_code",
                columnNames = {"tenant_id", "report_code"}),
        indexes = {
                @Index(name = "idx_reportdef_tenant", columnList = "tenant_id"),
                @Index(name = "idx_reportdef_status", columnList = "status")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class ReportDefinitionJpaEntity extends BaseJpaEntity {

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "report_code", nullable = false, length = 64)
    private String reportCode;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "status", nullable = false, length = 16)
    private String status;   // US-011b: ACTIVE / INACTIVE

    @OneToMany(mappedBy = "definition", cascade = CascadeType.ALL, orphanRemoval = true,
            fetch = FetchType.EAGER)
    @OrderBy("versionNumber ASC")
    private List<ReportDefinitionVersionJpaEntity> versions = new ArrayList<>();
}
