package com.reportplatform.core.incomingdata.application.port.out;

import com.reportplatform.core.incomingdata.application.view.IncomingDataView;
import com.reportplatform.core.incomingdata.domain.model.IncomingDataId;

import java.util.Optional;

public interface IncomingDataReadModel {
    /** Trả về metadata KHÔNG kèm payload (đề phòng payload lớn). */
    Optional<IncomingDataView> findDetail(IncomingDataId id);
}
