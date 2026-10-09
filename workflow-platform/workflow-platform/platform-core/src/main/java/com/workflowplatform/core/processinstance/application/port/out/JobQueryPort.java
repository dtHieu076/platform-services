package com.workflowplatform.core.processinstance.application.port.out;

import com.workflowplatform.core.processinstance.application.view.ProcessInstanceJobView;
import java.util.List;

public interface JobQueryPort {
  List<ProcessInstanceJobView> activeJobs(java.util.UUID processInstanceId);
}
