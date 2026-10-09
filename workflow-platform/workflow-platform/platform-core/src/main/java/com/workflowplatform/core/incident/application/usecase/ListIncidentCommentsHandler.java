package com.workflowplatform.core.incident.application.usecase;

import com.workflowplatform.core.incident.application.port.in.ListIncidentCommentsUseCase;
import com.workflowplatform.core.incident.application.port.out.IncidentCommentQueryPort;
import com.workflowplatform.core.incident.application.query.ListIncidentCommentsQuery;
import com.workflowplatform.core.incident.application.view.IncidentCommentView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public final class ListIncidentCommentsHandler implements ListIncidentCommentsUseCase {

  private final IncidentCommentQueryPort query;

  public List<IncidentCommentView> execute(ListIncidentCommentsQuery input) {
    return query.list(input);
  }
}
