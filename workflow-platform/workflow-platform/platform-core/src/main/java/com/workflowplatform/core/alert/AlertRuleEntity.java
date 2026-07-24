package com.workflowplatform.core.alert;

import com.workflowplatform.core.common.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Entity representing threshold-based alert rules.
 */
@Getter
@Setter
@Entity
@Table(name = "alert_rules")
public class AlertRuleEntity extends BaseEntity {

    @Column(name = "environment_id", nullable = false)
    private UUID environmentId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "metric_type", nullable = false, length = 100)
    private String metricType;

    @Column(name = "threshold_operator", nullable = false, length = 20)
    private String thresholdOperator;

    @Column(name = "threshold_value", nullable = false)
    private java.math.BigDecimal thresholdValue;

    @Column(name = "window_minutes", nullable = false)
    private Integer windowMinutes;

    @Column(name = "owner_team_id")
    private UUID ownerTeamId;

    @Column(name = "notification_channel_id", nullable = false)
    private UUID notificationChannelId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "extra_filters", columnDefinition = "jsonb")
    private Map<String, Object> extraFilters;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "created_by")
    private UUID createdBy;
}