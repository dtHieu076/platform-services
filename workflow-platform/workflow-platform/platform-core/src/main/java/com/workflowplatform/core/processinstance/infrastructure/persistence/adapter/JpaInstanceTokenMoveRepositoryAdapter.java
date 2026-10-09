package com.workflowplatform.core.processinstance.infrastructure.persistence.adapter;

import com.workflowplatform.core.processinstance.application.port.out.InstanceTokenMoveRepositoryPort;
import com.workflowplatform.core.processinstance.domain.model.InstanceTokenMove;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaInstanceTokenMoveRepositoryAdapter
    implements InstanceTokenMoveRepositoryPort {

  public InstanceTokenMove save(InstanceTokenMove move) {
    return move;
  }
}
