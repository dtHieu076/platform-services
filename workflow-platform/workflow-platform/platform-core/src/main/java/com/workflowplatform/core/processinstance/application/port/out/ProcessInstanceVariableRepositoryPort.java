package com.workflowplatform.core.processinstance.application.port.out;

import com.workflowplatform.core.processinstance.domain.model.ProcessInstanceVariable;
import java.util.*;

public interface ProcessInstanceVariableRepositoryPort {
  List<ProcessInstanceVariable> findByProcessInstanceId(UUID processInstanceId);

  Optional<ProcessInstanceVariable> findByNameAndScope(
      UUID processInstanceId, String name, Long scopeElementInstanceKey);

  ProcessInstanceVariable save(ProcessInstanceVariable variable);
}
