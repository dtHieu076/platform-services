package com.workflowplatform.core.incident.application.port.out;

import com.workflowplatform.core.incident.application.view.RelatedJobView;

public interface JobLookupPort { RelatedJobView relatedJob(java.util.UUID jobId); }
