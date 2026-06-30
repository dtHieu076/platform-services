package com.workflow_platform.core.alert;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "notification_channels")
public class NotificationChannelEntity extends BaseEntity {
    private String name;
    private String channelType;
    private String config;
    private boolean isEnabled;
    private UUID createdBy;
}
