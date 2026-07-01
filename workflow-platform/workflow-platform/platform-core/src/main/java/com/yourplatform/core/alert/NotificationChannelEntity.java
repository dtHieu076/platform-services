package com.yourplatform.core.alert;

import com.yourplatform.core.common.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** UC-57. */
@Getter
@Setter
@Entity
@Table(name = "notification_channels")
public class NotificationChannelEntity extends BaseEntity {

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "channel_type", nullable = false, length = 50)
    private String channelType; // email/slack/webhook

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "config", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> config; // e.g. {"webhook_url": "..."} â€” secrets masked on read

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;
}
