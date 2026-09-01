package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.adapter;

import com.workflowplatform.core.identityaccess.user.application.port.out.PasswordHistoryRepositoryPort;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.mapper.PasswordHistoryJpaMapper;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository.PasswordHistorySpringDataRepository;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;

/**
 * Adapter hiện thực hóa PasswordHistoryRepositoryPort kết nối Spring Data JPA.
 */
public final class JpaPasswordHistoryRepositoryAdapter implements PasswordHistoryRepositoryPort {

    private final PasswordHistorySpringDataRepository repository;
    private final PasswordHistoryJpaMapper mapper;

    public JpaPasswordHistoryRepositoryAdapter(
            PasswordHistorySpringDataRepository repository,
            PasswordHistoryJpaMapper mapper) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public List<String> findRecentPasswordHashes(UUID userId, int limit) {
        if (userId == null || limit <= 0) {
            return List.of();
        }
        return repository.findRecentHashesByUserId(userId, PageRequest.of(0, limit));
    }

    @Override
    public void recordPasswordHistory(UUID userId, String passwordHash, Instant createdAt) {
        if (userId == null || passwordHash == null || passwordHash.isBlank()) {
            return;
        }
        repository.save(mapper.toEntity(userId, passwordHash, createdAt));
    }

    @Override
    public void trimPasswordHistory(UUID userId, int keepCount) {
        if (userId == null || keepCount <= 0) {
            return;
        }

        List<UUID> allIdsDesc = repository.findIdsByUserIdOrderByCreatedAtDesc(userId);
        if (allIdsDesc.size() > keepCount) {
            List<UUID> keepIds = allIdsDesc.subList(0, keepCount);
            repository.deleteByUserIdAndIdNotIn(userId, keepIds);
        }
    }
}
