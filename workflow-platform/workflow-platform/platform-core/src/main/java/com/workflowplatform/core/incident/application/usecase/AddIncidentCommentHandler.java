package com.workflowplatform.core.incident.application.usecase;

import com.workflowplatform.core.incident.application.command.AddIncidentCommentCommand;
import com.workflowplatform.core.incident.application.port.in.AddIncidentCommentUseCase;
import com.workflowplatform.core.incident.application.port.out.*;
import com.workflowplatform.core.incident.application.view.IncidentCommentView;
import com.workflowplatform.core.incident.domain.model.IncidentComment;
import com.workflowplatform.core.incident.domain.policy.IncidentCommentPolicy;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public final class AddIncidentCommentHandler implements AddIncidentCommentUseCase {

  private final IncidentCommentRepositoryPort comments;
  private final IncidentCommentPolicy policy;
  private final ClockPort clock;

  public IncidentCommentView execute(AddIncidentCommentCommand input) {
    policy.validateContent(input.content());
    var saved =
        comments.save(
            IncidentComment.create(
                input.incidentId(), input.content(), input.actorId(), clock.now()));
    return new IncidentCommentView(
        saved.id().value(),
        saved.incidentId().value(),
        saved.content().value(),
        saved.createdBy(),
        null,
        saved.createdAt());
  }
}
