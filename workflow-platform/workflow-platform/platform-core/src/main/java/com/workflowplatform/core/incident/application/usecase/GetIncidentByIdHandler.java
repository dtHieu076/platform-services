package com.workflowplatform.core.incident.application.usecase;

import com.workflowplatform.core.incident.application.port.in.GetIncidentByIdUseCase;
import com.workflowplatform.core.incident.application.port.out.IncidentQueryPort;
import com.workflowplatform.core.incident.application.query.GetIncidentByIdQuery;
import com.workflowplatform.core.incident.application.view.IncidentDetailView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public final class GetIncidentByIdHandler implements GetIncidentByIdUseCase {

  private final IncidentQueryPort query;

  public IncidentDetailView execute(GetIncidentByIdQuery input) {
    return query.detail(input);
  }
}
