package com.reportplatform.core.job.application.port.out;

import java.util.Optional;
import java.util.UUID;

/**
 * §8.1 — Cross-feature port. Claim incoming data theo correlationId để render.
 * Adapter gọi incomingdata.application.port.in.ClaimIncomingDataUseCase.
 */
public interface IncomingDataClaimPort {

    /** Claim + trả về payload JSON. Empty nếu không tìm thấy data. */
    Optional<ClaimedData> claim(UUID tenantId, String correlationId, UUID jobId);

    /** Đánh dấu data đã consume (sau khi render xong). */
    void markConsumed(UUID incomingDataId);

    record ClaimedData(UUID incomingDataId, String payloadJson) {}
}
