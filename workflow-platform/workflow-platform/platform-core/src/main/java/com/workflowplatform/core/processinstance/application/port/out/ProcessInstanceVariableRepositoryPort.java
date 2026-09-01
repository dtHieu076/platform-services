package com.workflowplatform.core.processinstance.application.port.out;

import com.workflowplatform.core.processinstance.domain.model.ProcessInstanceVariable;
import java.util.*;

public interface ProcessInstanceVariableRepositoryPort {
    List<ProcessInstanceVariable> findByProcessInstanceId(UUID processInstanceId);
    ProcessInstanceVariable save(ProcessInstanceVariable variable);
}
