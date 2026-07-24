package com.reportplatform.core.consumer.application.port.in;

import com.reportplatform.core.consumer.application.query.GetConsumerQuery;
import com.reportplatform.core.consumer.application.view.ConsumerView;

public interface GetConsumerUseCase {
    ConsumerView execute(GetConsumerQuery query);
}
