package com.yourplatform.core.alert;

import com.yourplatform.core.common.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** UC-56. metric_type computed entirely from Platform DB shadow tables (incident_count, ...). */
@Getter
@Setter
@Entity
@Table(name = "alert_rules")
public class AlertRuleEntity extends BaseEntity {

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "metric_type", nullable = false, length = 100)
    private String metricType; // incident_count/instance_duration/task_pending_count/...

    @Column(name = "condition_operator", nullable = false, length = 20)
    private String conditionOperator; // gt/lt/gte/lte/eq

    @Column(name = "threshold_value", nullable = false)
    private double thresholdValue;

    @Column(name = "scope_team_id")
    private UUID scopeTeamId;

    @Column(name = "notification_channel_id")
    private UUID notificationChannelId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "extra_filters", columnDefinition = "jsonb")
    private Map<String, Object> extraFilters;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "created_by")
    private UUID createdBy;
}
