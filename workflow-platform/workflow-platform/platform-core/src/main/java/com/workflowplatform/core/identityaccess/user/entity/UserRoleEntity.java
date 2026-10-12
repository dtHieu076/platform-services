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
@Table(name = "user_roles")
@Getter
@Setter
@NoArgsConstructor
public class UserRoleEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Column(name = "role_name", nullable = false, length = 50)
  private String roleName;

  public static UserRoleEntity create(UUID userId, String roleName) {
    UserRoleEntity entity = new UserRoleEntity();
    entity.setUserId(Objects.requireNonNull(userId, "userId"));
    entity.setRoleName(Objects.requireNonNull(roleName, "roleName"));
    return entity;
  }
}
