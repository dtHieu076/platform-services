package com.workflowplatform.core.incident.application.usecase;

import com.workflowplatform.core.incident.application.command.DeleteIncidentCommentCommand;
import com.workflowplatform.core.incident.application.port.in.DeleteIncidentCommentUseCase;
import com.workflowplatform.core.incident.application.port.out.IncidentCommentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public final class DeleteIncidentCommentHandler implements DeleteIncidentCommentUseCase {

  private final IncidentCommentRepositoryPort comments;

  public Void execute(DeleteIncidentCommentCommand input) {
    comments.delete(input.commentId());
    return null;
  }
}
