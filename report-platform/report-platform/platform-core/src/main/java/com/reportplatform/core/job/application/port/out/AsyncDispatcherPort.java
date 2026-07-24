package com.reportplatform.core.job.application.port.out;

import com.reportplatform.core.job.domain.model.JobId;

/**
 * Push job vào hàng đợi async (Kafka). Consumer sẽ gọi ProcessJobUseCase.
 */
public interface AsyncDispatcherPort {
    void dispatch(JobId jobId);
}
