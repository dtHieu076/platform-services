package com.workflowplatform.core.processinstance.application.port.out;

public interface JobQueryPort {
    java.util.List<com.workflowplatform.core.processinstance.application.view.ProcessInstanceJobView> activeJobs(java.util.UUID processInstanceId);
}
