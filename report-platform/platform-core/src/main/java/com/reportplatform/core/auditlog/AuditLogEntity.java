package com.reportplatform.core.auditlog;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.tenant.TenantEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.type.SqlTypes;
import org.hibernate.annotations.JdbcTypeCode;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "audit_log")
public class AuditLogEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id")
    private TenantEntity tenant;

    @Column(name = "actor_type", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private ActorType actorType;

    @Column(name = "actor_id", length = 128)
    private String actorId;

    @Column(name = "action", length = 64, nullable = false)
    private String action;

    @Column(name = "target_entity_type", length = 32)
    private String targetEntityType;

    @Column(name = "target_entity_id")
    private java.util.UUID targetEntityId;

    @Column(name = "detail", columnDefinition = "JSONB")
    @JdbcTypeCode(SqlTypes.JSON)
    private String detail;

    @Column(name = "result", length = 8, nullable = false)
    @Enumerated(EnumType.STRING)
    private AuditResult result;

    public enum ActorType {
        ADMIN, CONSUMER, PROVIDER, SYSTEM
    }

    public enum AuditResult {
        SUCCESS, FAIL
    }
}
