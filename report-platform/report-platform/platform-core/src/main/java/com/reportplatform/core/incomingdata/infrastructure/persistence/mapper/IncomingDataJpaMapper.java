package com.reportplatform.core.incomingdata.infrastructure.persistence.mapper;

import com.reportplatform.core.incomingdata.domain.model.DataPayload;
import com.reportplatform.core.incomingdata.domain.model.IncomingData;
import com.reportplatform.core.incomingdata.domain.model.IncomingDataId;
import com.reportplatform.core.incomingdata.domain.model.IncomingDataStatus;
import com.reportplatform.core.incomingdata.infrastructure.persistence.entity.IncomingDataJpaEntity;
import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;

public final class IncomingDataJpaMapper {
    private IncomingDataJpaMapper() {}

    public static IncomingDataJpaEntity toJpa(IncomingData d) {
        IncomingDataJpaEntity e = new IncomingDataJpaEntity();
        e.setId(d.id().value());
        e.setTenantId(d.tenantId().value());
        e.setProviderId(d.providerId());
        e.setCorrelationId(d.correlationId().value());
        e.setPayloadJson(d.payload().json());
        e.setPayloadSizeBytes(d.payload().sizeBytes());
        e.setStatus(d.status().name());
        e.setReceivedAt(d.receivedAt());
        e.setExpiresAt(d.expiresAt());
        e.setClaimedByJobId(d.claimedByJobId());
        e.setClaimedAt(d.claimedAt());
        e.setConsumedAt(d.consumedAt());
        return e;
    }

    public static IncomingData toDomain(IncomingDataJpaEntity e) {
        return IncomingData.reconstitute(
                IncomingDataId.of(e.getId()),
                TenantId.of(e.getTenantId()),
                e.getProviderId(),
                CorrelationId.of(e.getCorrelationId()),
                new DataPayload(e.getPayloadJson(), e.getPayloadSizeBytes()),
                IncomingDataStatus.valueOf(e.getStatus()),
                e.getReceivedAt(),
                e.getExpiresAt(),
                e.getClaimedByJobId(),
                e.getClaimedAt(),
                e.getConsumedAt()
        );
    }
}
