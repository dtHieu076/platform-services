package com.reportplatform.core.consumer.application.port.in;

import com.reportplatform.core.consumer.application.query.ListConsumersQuery;
import com.reportplatform.core.consumer.application.view.ConsumerSummaryView;
import com.reportplatform.core.consumer.application.view.PageView;

public interface ListConsumersUseCase {
    PageView<ConsumerSummaryView> execute(ListConsumersQuery query);
}
