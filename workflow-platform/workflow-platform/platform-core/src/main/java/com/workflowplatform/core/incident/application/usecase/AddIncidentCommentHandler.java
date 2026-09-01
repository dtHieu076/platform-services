package com.workflowplatform.core.incident.application.usecase;

import com.workflowplatform.core.incident.application.command.AddIncidentCommentCommand;
import com.workflowplatform.core.incident.application.port.in.AddIncidentCommentUseCase;
import com.workflowplatform.core.incident.application.port.out.*;
import com.workflowplatform.core.incident.application.view.IncidentCommentView;
import com.workflowplatform.core.incident.domain.model.IncidentComment;
import com.workflowplatform.core.incident.domain.policy.IncidentCommentPolicy;
import java.time.Clock;

public final class AddIncidentCommentHandler implements AddIncidentCommentUseCase {
 private final IncidentCommentRepositoryPort comments; private final IncidentCommentPolicy policy; private final Clock clock;
 public AddIncidentCommentHandler(IncidentCommentRepositoryPort comments, IncidentCommentPolicy policy, Clock clock){this.comments=comments;this.policy=policy;this.clock=clock;}
 public IncidentCommentView execute(AddIncidentCommentCommand input){policy.validateContent(input.content()); var saved=comments.save(IncidentComment.create(input.incidentId(), input.content(), input.actorId(), clock.instant())); return new IncidentCommentView(saved.id().value(), saved.incidentId().value(), saved.content().value(), saved.createdBy(), null, saved.createdAt());}
}
