package com.reportplatform.core.tenant;

import com.reportplatform.core.common.base.BaseEntity;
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
@Table(name = "tenant")
public class TenantEntity extends BaseEntity {

    @Column(name = "tenant_code", length = 64, nullable = false, unique = true)
    private String tenantCode;

    @Column(name = "name", length = 255, nullable = false)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "status", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private TenantStatus status;

    public enum TenantStatus {
        ACTIVE, SUSPENDED, DEACTIVATED
    }
}
