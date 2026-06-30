package com.workflow_platform.core.systemconfig;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "system_configs")
public class SystemConfigEntity extends BaseEntity {
    private UUID environmentId;
    private String configGroup;
    private String configKey;
    private String configValue;
    private boolean isSecret;
    private int version;
    private String previousValue;
    private UUID updatedBy;
}
