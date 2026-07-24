package com.reportplatform.core.incomingdata.interfaces.rest.mapper;

import com.reportplatform.core.incomingdata.application.command.ReceiveIncomingDataCommand;
import com.reportplatform.core.incomingdata.application.view.IncomingDataView;
import com.reportplatform.core.incomingdata.interfaces.rest.dto.request.ReceiveIncomingDataRequest;
import com.reportplatform.core.incomingdata.interfaces.rest.dto.response.IncomingDataResponse;

public final class IncomingDataRestMapper {
    private IncomingDataRestMapper() {}

    public static ReceiveIncomingDataCommand toCommand(ReceiveIncomingDataRequest r) {
        return new ReceiveIncomingDataCommand(r.tenantId(), r.providerId(),
                r.correlationId(), r.payloadJson());
    }

    public static IncomingDataResponse toResponse(IncomingDataView v) {
        return new IncomingDataResponse(
                v.id(), v.tenantId(), v.providerId(), v.correlationId(),
                v.payloadSizeBytes(), v.status(),
                v.receivedAt(), v.expiresAt(),
                v.claimedByJobId(), v.claimedAt(), v.consumedAt()
        );
    }
}
