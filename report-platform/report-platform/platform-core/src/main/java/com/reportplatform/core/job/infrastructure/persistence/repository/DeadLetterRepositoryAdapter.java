package com.reportplatform.core.job.infrastructure.persistence.repository;

import com.reportplatform.core.job.application.port.out.DeadLetterRepository;
import com.reportplatform.core.job.domain.model.DeadLetterRecord;
import com.reportplatform.core.job.infrastructure.persistence.mapper.DeadLetterJpaMapper;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class DeadLetterRepositoryAdapter implements DeadLetterRepository {

    private final DeadLetterSpringDataRepository springData;

    public DeadLetterRepositoryAdapter(DeadLetterSpringDataRepository sd) {
        this.springData = Objects.requireNonNull(sd);
    }

    @Override public Optional<DeadLetterRecord> findById(UUID id) {
        return springData.findById(id).map(DeadLetterJpaMapper::toDomain);
    }

    @Override public DeadLetterRecord save(DeadLetterRecord record) {
        return DeadLetterJpaMapper.toDomain(springData.save(DeadLetterJpaMapper.toJpa(record)));
    }
}
