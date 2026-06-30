package com.workflow_platform.core.team;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.time.ZonedDateTime;

@Getter
@Setter
@Entity
@Table(name = "teams")
public class TeamEntity extends BaseEntity {
    private String name;
    private String displayName;
    private String description;
    private ZonedDateTime deletedAt;
}
