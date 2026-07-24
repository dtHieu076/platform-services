package com.reportplatform.core.incomingdata.application.port.out;

import com.reportplatform.core.incomingdata.domain.model.IncomingData;
import com.reportplatform.core.incomingdata.domain.model.IncomingDataId;
import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface IncomingDataRepository {

    Optional<IncomingData> findById(IncomingDataId id);

    /** Lookup theo tenant + correlationId. Trả về bản ghi mới nhất (nếu có multi). */
    Optional<IncomingData> findByTenantAndCorrelation(TenantId tenantId, CorrelationId correlationId);

    /**
     * Idempotency check: có active record (PENDING/CLAIMED) cho tenant+corrId không?
     */
    boolean existsActive(TenantId tenantId, CorrelationId correlationId);

    /**
     * Load các bản ghi PENDING đã hết hạn để expire. Giới hạn {@code limit} bản ghi/lần.
     */
    List<IncomingData> findExpiredPending(Instant now, int limit);

    IncomingData save(IncomingData data);
}
