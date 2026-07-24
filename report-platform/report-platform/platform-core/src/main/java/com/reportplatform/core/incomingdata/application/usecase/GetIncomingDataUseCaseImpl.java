package com.reportplatform.core.incomingdata.application.usecase;

import com.reportplatform.core.incomingdata.application.port.in.GetIncomingDataUseCase;
import com.reportplatform.core.incomingdata.application.port.out.IncomingDataReadModel;
import com.reportplatform.core.incomingdata.application.query.GetIncomingDataQuery;
import com.reportplatform.core.incomingdata.application.view.IncomingDataView;
import com.reportplatform.core.incomingdata.domain.exception.IncomingDataNotFoundException;
import com.reportplatform.core.incomingdata.domain.model.IncomingDataId;

import java.util.Objects;

public final class GetIncomingDataUseCaseImpl implements GetIncomingDataUseCase {

    private final IncomingDataReadModel readModel;

    public GetIncomingDataUseCaseImpl(IncomingDataReadModel rm) {
        this.readModel = Objects.requireNonNull(rm);
    }

    @Override
    public IncomingDataView execute(GetIncomingDataQuery q) {
        Objects.requireNonNull(q, "query");
        IncomingDataId id = IncomingDataId.of(q.incomingDataId());
        return readModel.findDetail(id).orElseThrow(() -> new IncomingDataNotFoundException(id));
    }
}
