package com.reportplatform.core.incomingdata.application.usecase;

import com.reportplatform.core.incomingdata.application.command.ClaimIncomingDataCommand;
import com.reportplatform.core.incomingdata.application.port.in.ClaimIncomingDataUseCase;
import com.reportplatform.core.incomingdata.application.port.out.IncomingDataEventPublisher;
import com.reportplatform.core.incomingdata.application.port.out.IncomingDataRepository;
import com.reportplatform.core.incomingdata.application.view.IncomingDataWithPayloadView;
import com.reportplatform.core.incomingdata.domain.exception.IncomingDataNotFoundException;
import com.reportplatform.core.incomingdata.domain.model.IncomingData;
import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.util.Objects;

public final class ClaimIncomingDataUseCaseImpl implements ClaimIncomingDataUseCase {

    private final IncomingDataRepository repository;
    private final IncomingDataEventPublisher publisher;

    public ClaimIncomingDataUseCaseImpl(IncomingDataRepository r, IncomingDataEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public IncomingDataWithPayloadView execute(ClaimIncomingDataCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TenantId tenantId = TenantId.of(cmd.tenantId());
        CorrelationId cid = CorrelationId.of(cmd.correlationId());
        IncomingData data = repository.findByTenantAndCorrelation(tenantId, cid)
                .orElseThrow(() -> new IncomingDataNotFoundException(tenantId, cid));
        data.claimBy(cmd.jobId());
        IncomingData saved = repository.save(data);
        publisher.publishAll(saved.pullDomainEvents());
        return IncomingDataViewFactory.withPayload(saved);
    }
}
