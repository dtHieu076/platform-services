package com.workflowplatform.core.processinstance.application.port.out;

import com.workflowplatform.core.processinstance.domain.model.ProcessInstance;
import java.util.*;

public interface ProcessInstanceRepositoryPort {
    Optional<ProcessInstance> findById(UUID id);
    Optional<ProcessInstance> findByIdAndEnvironment(UUID id, UUID environmentId);
    Optional<ProcessInstance> findByZeebeProcessInstanceKey(Long zeebeKey);
    ProcessInstance save(ProcessInstance instance);
}
