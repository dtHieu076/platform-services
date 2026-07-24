package com.workflowplatform.core.backgroundjob;

import com.workflowplatform.core.backgroundjob.dto.BackgroundJobResponse;
import java.util.UUID;

import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

public interface BackgroundJobService {
    BackgroundJobResponse getById(UUID id);

    void cancel(UUID id);

    StreamingResponseBody getJobLogCsvStream(UUID id);
}