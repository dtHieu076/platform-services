package com.workflowplatform.core.identityaccess.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "user_team_scopes")
@Getter
@Setter
@NoArgsConstructor
public class UserTeamScopeEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Column(name = "team_id", nullable = false)
  private UUID teamId;

  public static UserTeamScopeEntity create(UUID userId, UUID teamId) {
    UserTeamScopeEntity entity = new UserTeamScopeEntity();
    entity.setUserId(Objects.requireNonNull(userId, "userId"));
    entity.setTeamId(Objects.requireNonNull(teamId, "teamId"));
    return entity;
  }
}
