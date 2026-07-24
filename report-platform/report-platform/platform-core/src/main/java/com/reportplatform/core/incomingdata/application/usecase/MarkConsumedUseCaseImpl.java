package com.reportplatform.core.incomingdata.application.usecase;

import com.reportplatform.core.incomingdata.application.command.MarkConsumedCommand;
import com.reportplatform.core.incomingdata.application.port.in.MarkConsumedUseCase;
import com.reportplatform.core.incomingdata.application.port.out.IncomingDataEventPublisher;
import com.reportplatform.core.incomingdata.application.port.out.IncomingDataRepository;
import com.reportplatform.core.incomingdata.domain.exception.IncomingDataNotFoundException;
import com.reportplatform.core.incomingdata.domain.model.IncomingData;
import com.reportplatform.core.incomingdata.domain.model.IncomingDataId;

import java.util.Objects;

public final class MarkConsumedUseCaseImpl implements MarkConsumedUseCase {

    private final IncomingDataRepository repository;
    private final IncomingDataEventPublisher publisher;

    public MarkConsumedUseCaseImpl(IncomingDataRepository r, IncomingDataEventPublisher p) {
        this.repository = Objects.requireNonNull(r);
        this.publisher = Objects.requireNonNull(p);
    }

    @Override
    public void execute(MarkConsumedCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        IncomingDataId id = IncomingDataId.of(cmd.incomingDataId());
        IncomingData data = repository.findById(id)
                .orElseThrow(() -> new IncomingDataNotFoundException(id));
        data.markConsumed();
        IncomingData saved = repository.save(data);
        publisher.publishAll(saved.pullDomainEvents());
    }
}
