package com.workflowplatform.core.identityaccess.authentication.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "login_failures")
@Getter
@Setter
@NoArgsConstructor
public class LoginFailureEntity {

  @Id private UUID id;

  @Column(name = "email", nullable = false, unique = true)
  private String email;

  @Column(name = "ip_address")
  private String ipAddress;

  @Column(name = "failed_attempts", nullable = false)
  private int failedAttempts;

  @Column(name = "first_failure_at")
  private Instant firstFailureAt;

  @Column(name = "locked_until")
  private Instant lockedUntil;

  public static LoginFailureEntity create(String email, String ipAddress, Instant now) {
    LoginFailureEntity entity = new LoginFailureEntity();
    entity.setId(UUID.randomUUID());
    entity.setEmail(email);
    entity.setIpAddress(ipAddress);
    entity.setFailedAttempts(1);
    entity.setFirstFailureAt(now);
    return entity;
  }
}
