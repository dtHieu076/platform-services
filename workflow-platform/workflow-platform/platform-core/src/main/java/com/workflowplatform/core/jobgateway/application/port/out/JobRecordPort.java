package com.workflowplatform.core.jobgateway.application.port.out;

import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import java.util.Optional;
import java.util.UUID;

public interface JobRecordPort {
    Optional<UUID> findLockedServiceId(JobKey jobKey);
}
