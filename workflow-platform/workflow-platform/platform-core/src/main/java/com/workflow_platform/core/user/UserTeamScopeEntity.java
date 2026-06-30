package com.workflow_platform.core.user;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.time.ZonedDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "user_team_scopes")
public class UserTeamScopeEntity extends BaseEntity {
    private UUID userId;
    private UUID teamId;
    private UUID grantedBy;
    private ZonedDateTime grantedAt;
    private ZonedDateTime revokedAt;
}
