package com.workflowplatform.core.backgroundjob.application.port.out;

import com.workflowplatform.core.backgroundjob.application.query.*;
import com.workflowplatform.core.backgroundjob.application.result.*;

public interface BackgroundJobQueryPort {
    BackgroundJobDetails get(GetBackgroundJobQuery query);
    BackgroundJobPageView list(ListBackgroundJobsQuery query);
}
