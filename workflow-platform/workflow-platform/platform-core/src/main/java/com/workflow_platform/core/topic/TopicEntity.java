package com.workflow_platform.core.topic;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "topics")
public class TopicEntity extends BaseEntity {
    private UUID environmentId;
    private String name;
    private String description;
    private UUID ownerTeamId;
}
