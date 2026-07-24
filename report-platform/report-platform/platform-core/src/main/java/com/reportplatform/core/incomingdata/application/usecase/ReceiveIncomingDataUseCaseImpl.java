package com.reportplatform.core.incomingdata.application.usecase;

import com.reportplatform.core.incomingdata.application.command.ReceiveIncomingDataCommand;
import com.reportplatform.core.incomingdata.application.port.in.ReceiveIncomingDataUseCase;
import com.reportplatform.core.incomingdata.application.port.out.IncomingDataEventPublisher;
import com.reportplatform.core.incomingdata.application.port.out.IncomingDataRepository;
import com.reportplatform.core.incomingdata.application.port.out.IncomingDataTtlProvider;
import com.reportplatform.core.incomingdata.application.view.IncomingDataView;
import com.reportplatform.core.incomingdata.domain.exception.DuplicateCorrelationIdException;
import com.reportplatform.core.incomingdata.domain.model.DataPayload;
import com.reportplatform.core.incomingdata.domain.model.IncomingData;
import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;

public final class ReceiveIncomingDataUseCaseImpl implements ReceiveIncomingDataUseCase {

    private final IncomingDataRepository repository;
    private final IncomingDataEventPublisher publisher;
    private final IncomingDataTtlProvider ttlProvider;

    public ReceiveIncomingDataUseCaseImpl(IncomingDataRepository r, IncomingDataEventPublisher p,
                                          IncomingDataTtlProvider t) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
        this.ttlProvider = Objects.requireNonNull(t);
    }

    @Override
    public IncomingDataView execute(ReceiveIncomingDataCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        TenantId tenantId = TenantId.of(cmd.tenantId());
        CorrelationId cid = CorrelationId.of(cmd.correlationId());

        if (repository.existsActive(tenantId, cid)) {
            throw new DuplicateCorrelationIdException(tenantId, cid);
        }

        DataPayload payload = DataPayload.of(cmd.payloadJson());
        Instant expiresAt = Instant.now().plus(ttlProvider.getTtl());
        IncomingData data = IncomingData.receive(tenantId, cmd.providerId(), cid, payload, expiresAt);
        IncomingData saved = repository.save(data);
        publisher.publishAll(saved.pullDomainEvents());
        return IncomingDataViewFactory.of(saved);
    }
}
