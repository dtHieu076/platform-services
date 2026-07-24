package com.reportplatform.core.incomingdata.infrastructure.persistence.repository;

import com.reportplatform.core.incomingdata.application.port.out.IncomingDataRepository;
import com.reportplatform.core.incomingdata.domain.model.IncomingData;
import com.reportplatform.core.incomingdata.domain.model.IncomingDataId;
import com.reportplatform.core.incomingdata.infrastructure.persistence.mapper.IncomingDataJpaMapper;
import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;

import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class IncomingDataRepositoryAdapter implements IncomingDataRepository {

    private final IncomingDataSpringDataRepository springData;

    public IncomingDataRepositoryAdapter(IncomingDataSpringDataRepository sd) {
        this.springData = Objects.requireNonNull(sd);
    }

    @Override public Optional<IncomingData> findById(IncomingDataId id) {
        return springData.findById(id.value()).map(IncomingDataJpaMapper::toDomain);
    }

    @Override
    public Optional<IncomingData> findByTenantAndCorrelation(TenantId tid, CorrelationId cid) {
        return springData
                .findFirstByTenantIdAndCorrelationIdOrderByReceivedAtDesc(tid.value(), cid.value())
                .map(IncomingDataJpaMapper::toDomain);
    }

    @Override public boolean existsActive(TenantId tid, CorrelationId cid) {
        return springData.existsActive(tid.value(), cid.value());
    }

    @Override public List<IncomingData> findExpiredPending(Instant now, int limit) {
        return springData.findExpiredPending(now, PageRequest.of(0, limit))
                .stream().map(IncomingDataJpaMapper::toDomain).toList();
    }

    @Override public IncomingData save(IncomingData d) {
        return IncomingDataJpaMapper.toDomain(springData.save(IncomingDataJpaMapper.toJpa(d)));
    }
}
