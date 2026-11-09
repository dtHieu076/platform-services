// entity/LoginFailureEntity.java
package com.workflowplatform.core.identityaccess.authentication.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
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

    public static final int MAX_ATTEMPTS = 5;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    public static final Duration WINDOW = Duration.ofMinutes(15);

    @Id
    private UUID id;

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

    public static LoginFailureEntity create(String email, String ipAddress) {
        LoginFailureEntity entity = new LoginFailureEntity();
        entity.setId(UUID.randomUUID());
        entity.setEmail(email);
        entity.setIpAddress(ipAddress);
        return entity;
    }

    /**
     * Ghi nhận 1 lần đăng nhập thất bại. Trả về tổng số lần fail trong window hiện tại.
     * Reset counter nếu đã qua window. Lock tài khoản khi đạt MAX_ATTEMPTS.
     */
    public int recordFailureAttempt(Instant now, String ipAddress) {
        this.ipAddress = ipAddress;

        if (firstFailureAt == null
                || Duration.between(firstFailureAt, now).compareTo(WINDOW) > 0) {
            this.failedAttempts = 1;
            this.firstFailureAt = now;
            this.lockedUntil = null;
            return this.failedAttempts;
        }

        this.failedAttempts = this.failedAttempts + 1;
        if (this.failedAttempts >= MAX_ATTEMPTS) {
            this.lockedUntil = now.plus(LOCK_DURATION);
        }
        return this.failedAttempts;
    }

    public boolean isCurrentlyLocked(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }
}