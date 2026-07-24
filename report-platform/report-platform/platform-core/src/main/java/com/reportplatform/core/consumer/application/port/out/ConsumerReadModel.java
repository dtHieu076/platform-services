package com.reportplatform.core.consumer.application.port.out;

import com.reportplatform.core.consumer.application.query.ListConsumersQuery;
import com.reportplatform.core.consumer.application.view.ConsumerSummaryView;
import com.reportplatform.core.consumer.application.view.ConsumerView;
import com.reportplatform.core.consumer.application.view.PageView;
import com.reportplatform.core.consumer.domain.model.ConsumerId;

import java.util.Optional;

public interface ConsumerReadModel {
    Optional<ConsumerView> findDetail(ConsumerId id);
    PageView<ConsumerSummaryView> search(ListConsumersQuery query);
}
