package com.workflowplatform.core.processinstance.infrastructure.persistence.adapter;

import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceElementRepositoryPort;
import com.workflowplatform.core.processinstance.domain.model.ProcessInstanceElement;
import java.util.*;

public final class JpaProcessInstanceElementRepositoryAdapter implements ProcessInstanceElementRepositoryPort {
  public List<ProcessInstanceElement> findByProcessInstanceId(UUID processInstanceId){return List.of();}
  public List<ProcessInstanceElement> findActiveByProcessInstanceId(UUID processInstanceId){return List.of();}
  public ProcessInstanceElement save(ProcessInstanceElement element){return element;}
}
