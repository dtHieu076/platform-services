package com.reportplatform.core.incomingdata.application.usecase;

import com.reportplatform.core.incomingdata.application.view.IncomingDataView;
import com.reportplatform.core.incomingdata.application.view.IncomingDataWithPayloadView;
import com.reportplatform.core.incomingdata.domain.model.IncomingData;

final class IncomingDataViewFactory {
    private IncomingDataViewFactory() {}

    static IncomingDataView of(IncomingData d) {
        return new IncomingDataView(
                d.id().value(), d.tenantId().value(), d.providerId(),
                d.correlationId().value(),
                d.payload().sizeBytes(),
                d.status(),
                d.receivedAt(), d.expiresAt(),
                d.claimedByJobId(), d.claimedAt(), d.consumedAt()
        );
    }

    static IncomingDataWithPayloadView withPayload(IncomingData d) {
        return new IncomingDataWithPayloadView(of(d), d.payload().json());
    }
}
