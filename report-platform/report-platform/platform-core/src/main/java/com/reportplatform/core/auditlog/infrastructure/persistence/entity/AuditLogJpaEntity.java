package com.reportplatform.core.auditlog.infrastructure.persistence.entity;

import com.reportplatform.core.platform.persistence.BaseJpaEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * AuditLog dùng {@code occurred_at} riêng thay vì createdAt để đảm bảo
 * timestamp = thời điểm hành động xảy ra (do domain set), không phải lúc insert.
 * KHÔNG kế thừa updatedAt/createdAt qua BaseJpaEntity là chấp nhận được;
 * ở đây kế thừa để đơn giản — occurred_at là cột nghiệp vụ riêng.
 */
@Entity
@Table(name = "audit_log")
@Getter
@Setter
@NoArgsConstructor
public class AuditLogJpaEntity extends BaseJpaEntity {

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "actor_type", nullable = false, length = 16)
    private String actorType;

    @Column(name = "actor_id")
    private UUID actorId;

    @Column(name = "actor_label", length = 128)
    private String actorLabel;

    @Column(name = "action", nullable = false, length = 64)
    private String action;

    @Column(name = "result", nullable = false, length = 16)
    private String result;

    @Column(name = "target_type", length = 32)
    private String targetType;

    @Column(name = "target_id")
    private UUID targetId;

    @Column(name = "error_code", length = 64)
    private String errorCode;

    @Column(name = "metadata_json", columnDefinition = "TEXT")
    private String metadataJson;
}
