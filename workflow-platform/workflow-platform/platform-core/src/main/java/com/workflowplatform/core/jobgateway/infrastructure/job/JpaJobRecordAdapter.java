package com.workflowplatform.core.jobgateway.infrastructure.job;

import com.workflowplatform.core.jobgateway.application.port.out.JobRecordPort;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import java.util.Optional;
import java.util.UUID;

public final class JpaJobRecordAdapter implements JobRecordPort {
    @Override
    public Optional<UUID> findLockedServiceId(JobKey jobKey) {
        return Optional.empty();
    }
}
