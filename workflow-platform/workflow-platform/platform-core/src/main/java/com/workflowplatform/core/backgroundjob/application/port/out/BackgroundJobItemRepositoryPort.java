package com.workflowplatform.core.backgroundjob.application.port.out;

import com.workflowplatform.core.backgroundjob.domain.model.BackgroundJobItem;
import java.util.*;

public interface BackgroundJobItemRepositoryPort {
    BackgroundJobItem save(BackgroundJobItem item);
    java.util.List<BackgroundJobItem> findByJobId(UUID jobId);
}
