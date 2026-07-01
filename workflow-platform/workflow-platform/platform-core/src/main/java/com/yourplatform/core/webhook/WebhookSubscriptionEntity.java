package com.yourplatform.core.webhook;

import com.yourplatform.core.common.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * UC-68. secret_encrypted (AES-GCM, two-way) â€” NOT secret_hash, since HMAC signing
 * requires the raw secret (technical-debt note carried over from Camunda-7 version).
 */
@Getter
@Setter
@Entity
@Table(name = "webhook_subscriptions")
public class WebhookSubscriptionEntity extends BaseEntity {

    @Column(name = "target_url", nullable = false)
    private String targetUrl;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "event_types", nullable = false, columnDefinition = "jsonb")
    private List<String> eventTypes; // instance.completed, instance.terminated, incident.opened, ...

    @Column(name = "scope_team_id")
    private UUID scopeTeamId;

    @Column(name = "secret_encrypted", nullable = false)
    private String secretEncrypted; // AES-GCM, decrypted only to sign HMAC-SHA256 payload

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "created_by")
    private UUID createdBy;
}
