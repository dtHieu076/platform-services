package com.reportplatform.core.consumer.application.usecase;

import com.reportplatform.core.consumer.application.port.in.GetConsumerUseCase;
import com.reportplatform.core.consumer.application.port.out.ConsumerReadModel;
import com.reportplatform.core.consumer.application.query.GetConsumerQuery;
import com.reportplatform.core.consumer.application.view.ConsumerView;
import com.reportplatform.core.consumer.domain.exception.ConsumerNotFoundException;
import com.reportplatform.core.consumer.domain.model.ConsumerId;

import java.util.Objects;

public final class GetConsumerUseCaseImpl implements GetConsumerUseCase {
    private final ConsumerReadModel readModel;
    public GetConsumerUseCaseImpl(ConsumerReadModel rm) { this.readModel = Objects.requireNonNull(rm); }
    @Override
    public ConsumerView execute(GetConsumerQuery q) {
        Objects.requireNonNull(q, "query");
        ConsumerId id = ConsumerId.of(q.consumerId());
        return readModel.findDetail(id).orElseThrow(() -> new ConsumerNotFoundException(id));
    }
}
