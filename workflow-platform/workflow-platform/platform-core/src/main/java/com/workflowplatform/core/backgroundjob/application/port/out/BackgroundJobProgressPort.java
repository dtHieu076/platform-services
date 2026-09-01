package com.workflowplatform.core.backgroundjob.application.port.out;

import java.util.*;

public interface BackgroundJobProgressPort{
    OptionalLong currentProcessedCount(UUID jobId);
}
