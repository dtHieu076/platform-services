package com.workflowplatform.core.incident.application.usecase;

import com.workflowplatform.core.incident.application.port.in.LookupIncidentsUseCase;
import com.workflowplatform.core.incident.application.port.out.IncidentQueryPort;
import com.workflowplatform.core.incident.application.query.LookupIncidentsQuery;
import com.workflowplatform.core.incident.application.view.IncidentLookupView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public final class LookupIncidentsHandler implements LookupIncidentsUseCase {

  private final IncidentQueryPort query;

  public List<IncidentLookupView> execute(LookupIncidentsQuery input) {
    return query.lookup(input);
  }
}
