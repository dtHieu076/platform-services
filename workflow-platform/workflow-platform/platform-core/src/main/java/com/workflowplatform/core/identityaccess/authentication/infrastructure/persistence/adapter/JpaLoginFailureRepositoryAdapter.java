package com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.adapter;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.LoginFailureRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.domain.valueobject.LoginFailureWindow;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.entity.LoginFailureJpaEntity;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.repository.LoginFailureSpringDataRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Adapter quản lý lưu trữ trạng thái đăng nhập thất bại và cửa sổ khóa Brute-force (5 lần / 15 phút).
 */
public final class JpaLoginFailureRepositoryAdapter implements LoginFailureRepositoryPort {

    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    private static final Duration WINDOW_DURATION = Duration.ofMinutes(15);

    private final LoginFailureSpringDataRepository repository;

    public JpaLoginFailureRepositoryAdapter(LoginFailureSpringDataRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    @Override
    public LoginFailureWindow currentWindow(String email, Instant now) {
        if (email == null || email.isBlank()) {
            return new LoginFailureWindow(0, null, null);
        }

        return repository.findByEmail(email.trim().toLowerCase(java.util.Locale.ROOT))
                .map(entity -> {
                    // Nếu thời hạn khóa đã qua, reset cửa sổ
                    if (entity.getLockedUntil() != null && !entity.getLockedUntil().isAfter(now)) {
                        return new LoginFailureWindow(0, null, null);
                    }
                    // Nếu cửa sổ thất bại cũ đã quá 15 phút, coi như bắt đầu lại
                    if (entity.getFirstFailureAt() != null
                            && Duration.between(entity.getFirstFailureAt(), now).compareTo(WINDOW_DURATION) > 0) {
                        return new LoginFailureWindow(0, null, null);
                    }
                    return new LoginFailureWindow(entity.getFailedAttempts(), entity.getFirstFailureAt(),
                            entity.getLockedUntil());
                })
                .orElseGet(() -> new LoginFailureWindow(0, null, null));
    }

    @Override
    public int recordFailure(String email, String ipAddress, Instant now) {
        if (email == null || email.isBlank()) {
            return 1;
        }

        String normalizedEmail = email.trim().toLowerCase(java.util.Locale.ROOT);
        LoginFailureJpaEntity entity = repository.findByEmail(normalizedEmail)
                .orElseGet(() -> {
                    LoginFailureJpaEntity newEntity = new LoginFailureJpaEntity();
                    newEntity.setId(UUID.randomUUID());
                    newEntity.setEmail(normalizedEmail);
                    return newEntity;
                });

        entity.setIpAddress(ipAddress);

        // Reset bộ đếm nếu lần thất bại đầu tiên đã vượt quá 15 phút trước
        if (entity.getFirstFailureAt() == null
                || Duration.between(entity.getFirstFailureAt(), now).compareTo(WINDOW_DURATION) > 0) {
            entity.setFailedAttempts(1);
            entity.setFirstFailureAt(now);
            entity.setLockedUntil(null);
        } else {
            int nextCount = entity.getFailedAttempts() + 1;
            entity.setFailedAttempts(nextCount);
            if (nextCount >= 5) {
                entity.setLockedUntil(now.plus(LOCK_DURATION));
            }
        }

        repository.save(entity);
        return entity.getFailedAttempts();
    }

    @Override
    public void clearFailures(String email) {
        if (email != null && !email.isBlank()) {
            repository.deleteByEmail(email.trim().toLowerCase(java.util.Locale.ROOT));
        }
    }

    @Override
    public int unlockExpired(Instant now) {
        return repository.deleteExpiredLocks(now);
    }
}