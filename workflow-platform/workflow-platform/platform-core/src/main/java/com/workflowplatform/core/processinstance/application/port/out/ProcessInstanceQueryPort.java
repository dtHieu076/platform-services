package com.workflowplatform.core.processinstance.application.port.out;

import com.workflowplatform.core.processinstance.application.query.*;
import com.workflowplatform.core.processinstance.application.view.*;
import java.util.*;

public interface ProcessInstanceQueryPort {
    ProcessInstancePageView list(ListProcessInstancesQuery query);
    ProcessInstanceView get(GetProcessInstanceByIdQuery query);
    ProcessInstanceDetailView detail(GetProcessInstanceDetailQuery query);
    ProcessInstanceSummaryView summary(GetProcessInstanceSummaryQuery query);
    List<ProcessInstanceView> lookup(LookupProcessInstancesQuery query);
}
