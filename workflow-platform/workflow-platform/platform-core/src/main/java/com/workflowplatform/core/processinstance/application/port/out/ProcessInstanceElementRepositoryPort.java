package com.workflowplatform.core.processinstance.application.port.out;

import com.workflowplatform.core.processinstance.domain.model.ProcessInstanceElement;
import java.util.*;

public interface ProcessInstanceElementRepositoryPort {
  List<ProcessInstanceElement> findByProcessInstanceId(UUID processInstanceId);

  List<ProcessInstanceElement> findActiveByProcessInstanceId(UUID processInstanceId);

  Optional<ProcessInstanceElement> findByElementInstanceKey(Long elementInstanceKey);

  ProcessInstanceElement save(ProcessInstanceElement element);
}
