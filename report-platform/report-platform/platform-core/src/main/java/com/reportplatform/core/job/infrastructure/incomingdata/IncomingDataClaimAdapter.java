package com.reportplatform.core.job.infrastructure.incomingdata;

import com.reportplatform.core.incomingdata.application.command.ClaimIncomingDataCommand;
import com.reportplatform.core.incomingdata.application.command.MarkConsumedCommand;
import com.reportplatform.core.incomingdata.application.port.in.ClaimIncomingDataUseCase;
import com.reportplatform.core.incomingdata.application.port.in.MarkConsumedUseCase;
import com.reportplatform.core.incomingdata.application.view.IncomingDataWithPayloadView;
import com.reportplatform.core.job.application.port.out.IncomingDataClaimPort;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * §8.1 — Cross-feature adapter. Impl {@link IncomingDataClaimPort} bằng cách gọi
 * {@code incomingdata.application.port.in.ClaimIncomingDataUseCase} + {@code MarkConsumedUseCase}.
 */
public final class IncomingDataClaimAdapter implements IncomingDataClaimPort {

    private final ClaimIncomingDataUseCase claimUseCase;
    private final MarkConsumedUseCase markConsumedUseCase;

    public IncomingDataClaimAdapter(ClaimIncomingDataUseCase claimUseCase,
                                    MarkConsumedUseCase markConsumedUseCase) {
        this.claimUseCase = Objects.requireNonNull(claimUseCase);
        this.markConsumedUseCase = Objects.requireNonNull(markConsumedUseCase);
    }

    @Override
    public Optional<ClaimedData> claim(UUID tenantId, String correlationId, UUID jobId) {
        try {
            IncomingDataWithPayloadView view = claimUseCase.execute(
                    new ClaimIncomingDataCommand(tenantId, correlationId, jobId));
            return Optional.of(new ClaimedData(view.metadata().id(), view.payloadJson()));
        } catch (RuntimeException ex) {
            // NotFound / invalid transition → coi như không claim được.
            return Optional.empty();
        }
    }

    @Override
    public void markConsumed(UUID incomingDataId) {
        markConsumedUseCase.execute(new MarkConsumedCommand(incomingDataId));
    }
}
