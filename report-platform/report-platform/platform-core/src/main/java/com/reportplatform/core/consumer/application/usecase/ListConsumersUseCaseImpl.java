package com.reportplatform.core.consumer.application.usecase;

import com.reportplatform.core.consumer.application.port.in.ListConsumersUseCase;
import com.reportplatform.core.consumer.application.port.out.ConsumerReadModel;
import com.reportplatform.core.consumer.application.query.ListConsumersQuery;
import com.reportplatform.core.consumer.application.view.ConsumerSummaryView;
import com.reportplatform.core.consumer.application.view.PageView;

import java.util.Objects;

public final class ListConsumersUseCaseImpl implements ListConsumersUseCase {
    private final ConsumerReadModel readModel;
    public ListConsumersUseCaseImpl(ConsumerReadModel rm) { this.readModel = Objects.requireNonNull(rm); }
    @Override
    public PageView<ConsumerSummaryView> execute(ListConsumersQuery q) {
        return readModel.search(Objects.requireNonNull(q, "query"));
    }
}
