package com.workflowplatform.core.backgroundjob.application.port.out;

import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobItemView;
import java.util.UUID;
import java.util.stream.Stream;

public interface BackgroundJobItemQueryPort{
    Stream<BackgroundJobItemView> streamByJobId(UUID jobId);
}
