package com.reportplatform.core.sharepermission;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.tenant.TenantEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "report_share_permission")
public class ReportSharePermissionEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_tenant_id", nullable = false)
    private TenantEntity ownerTenant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_tenant_id", nullable = false)
    private TenantEntity targetTenant;

    @Column(name = "report_code", length = 128, nullable = false)
    private String reportCode;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "created_by")
    private java.util.UUID createdBy;
}
