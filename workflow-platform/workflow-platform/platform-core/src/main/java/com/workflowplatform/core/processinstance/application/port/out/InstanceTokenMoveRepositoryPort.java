package com.workflowplatform.core.processinstance.application.port.out;

import com.workflowplatform.core.processinstance.domain.model.InstanceTokenMove;

public interface InstanceTokenMoveRepositoryPort {
  InstanceTokenMove save(InstanceTokenMove move);
}
