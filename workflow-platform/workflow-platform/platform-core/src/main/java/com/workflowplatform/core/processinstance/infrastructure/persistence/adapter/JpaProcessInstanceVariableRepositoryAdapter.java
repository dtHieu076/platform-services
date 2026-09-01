package com.workflowplatform.core.processinstance.infrastructure.persistence.adapter;

import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceVariableRepositoryPort;
import com.workflowplatform.core.processinstance.domain.model.ProcessInstanceVariable;
import java.util.*;

public final class JpaProcessInstanceVariableRepositoryAdapter implements ProcessInstanceVariableRepositoryPort {
  public List<ProcessInstanceVariable> findByProcessInstanceId(UUID processInstanceId){return List.of();}
  public ProcessInstanceVariable save(ProcessInstanceVariable variable){return variable;}
}
