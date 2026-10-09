package com.workflowplatform.core.incident.interfaces.rest;

import com.workflowplatform.core.incident.application.command.AddIncidentCommentCommand;
import com.workflowplatform.core.incident.application.command.BulkRetryIncidentCommand;
import com.workflowplatform.core.incident.application.command.DeleteIncidentCommentCommand;
import com.workflowplatform.core.incident.application.command.ResolveIncidentCommand;
import com.workflowplatform.core.incident.application.command.RetryIncidentCommand;
import com.workflowplatform.core.incident.application.port.in.AddIncidentCommentUseCase;
import com.workflowplatform.core.incident.application.port.in.BulkRetryIncidentUseCase;
import com.workflowplatform.core.incident.application.port.in.DeleteIncidentCommentUseCase;
import com.workflowplatform.core.incident.application.port.in.GetIncidentByIdUseCase;
import com.workflowplatform.core.incident.application.port.in.ListIncidentCommentsUseCase;
import com.workflowplatform.core.incident.application.port.in.ListIncidentsUseCase;
import com.workflowplatform.core.incident.application.port.in.ResolveIncidentUseCase;
import com.workflowplatform.core.incident.application.port.in.RetryIncidentUseCase;
import com.workflowplatform.core.incident.application.query.GetIncidentByIdQuery;
import com.workflowplatform.core.incident.application.query.ListIncidentCommentsQuery;
import com.workflowplatform.core.incident.application.query.ListIncidentsQuery;
import com.workflowplatform.core.incident.application.view.BulkRetryIncidentView;
import com.workflowplatform.core.incident.application.view.IncidentCommentView;
import com.workflowplatform.core.incident.application.view.IncidentDetailView;
import com.workflowplatform.core.incident.application.view.IncidentPageView;
import com.workflowplatform.core.incident.application.view.ResolveIncidentView;
import com.workflowplatform.core.incident.application.view.RetryIncidentView;
import com.workflowplatform.core.incident.interfaces.rest.request.AddIncidentCommentRequest;
import com.workflowplatform.core.incident.interfaces.rest.request.BulkRetryIncidentRequest;
import com.workflowplatform.core.incident.interfaces.rest.request.ResolveIncidentRequest;
import com.workflowplatform.core.incident.interfaces.rest.request.RetryIncidentRequest;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/incidents")
@RequiredArgsConstructor
public class IncidentController {

  private final ListIncidentsUseCase list;
  private final GetIncidentByIdUseCase get;
  private final RetryIncidentUseCase retry;
  private final BulkRetryIncidentUseCase bulkRetry;
  private final ResolveIncidentUseCase resolve;
  private final AddIncidentCommentUseCase addComment;
  private final DeleteIncidentCommentUseCase deleteComment;
  private final ListIncidentCommentsUseCase comments;

  @GetMapping
  public ResponseEntity<IncidentPageView> list(
      @RequestHeader("X-Environment-Id") UUID environmentId,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) UUID processDefinitionId,
      @RequestParam(required = false) UUID topicId,
      @RequestParam(required = false) String incidentType,
      @RequestParam(required = false) Instant createdAfter,
      @RequestParam(required = false) Instant createdBefore,
      @RequestParam(defaultValue = "createdAt") String sortBy,
      @RequestParam(defaultValue = "desc") String sortDir) {
    return ResponseEntity.ok(
        list.execute(
            new ListIncidentsQuery(
                environmentId,
                page,
                pageSize,
                status,
                processDefinitionId,
                topicId,
                incidentType,
                createdAfter,
                createdBefore,
                sortBy,
                sortDir)));
  }

  @GetMapping("/{id}")
  public ResponseEntity<IncidentDetailView> get(
      @RequestHeader("X-Environment-Id") UUID environmentId, @PathVariable UUID id) {
    return ResponseEntity.ok(get.execute(new GetIncidentByIdQuery(environmentId, id)));
  }

  @PostMapping("/{id}/retry")
  public ResponseEntity<RetryIncidentView> retry(
      @RequestHeader("X-Environment-Id") UUID environmentId,
      @PathVariable UUID id,
      @RequestBody RetryIncidentRequest request) {
    return ResponseEntity.ok(
        retry.execute(
            new RetryIncidentCommand(environmentId, id, request.note(), new UUID(0L, 0L))));
  }

  @PostMapping("/bulk-retry")
  public ResponseEntity<BulkRetryIncidentView> bulkRetry(
      @RequestHeader("X-Environment-Id") UUID environmentId,
      @RequestBody BulkRetryIncidentRequest request) {
    return ResponseEntity.accepted()
        .body(
            bulkRetry.execute(
                new BulkRetryIncidentCommand(
                    environmentId,
                    request.status(),
                    request.processDefinitionId(),
                    request.topicId(),
                    request.incidentType(),
                    request.createdAfter(),
                    request.createdBefore(),
                    request.note(),
                    new UUID(0L, 0L))));
  }

  @PostMapping("/{id}/resolve")
  public ResponseEntity<ResolveIncidentView> resolve(
      @RequestHeader("X-Environment-Id") UUID environmentId,
      @PathVariable UUID id,
      @RequestBody ResolveIncidentRequest request) {
    return ResponseEntity.ok(
        resolve.execute(
            new ResolveIncidentCommand(
                environmentId, id, request.resolutionNote(), new UUID(0L, 0L))));
  }

  @GetMapping("/{id}/comments")
  public ResponseEntity<List<IncidentCommentView>> comments(
      @RequestHeader("X-Environment-Id") UUID environmentId, @PathVariable UUID id) {
    return ResponseEntity.ok(comments.execute(new ListIncidentCommentsQuery(environmentId, id)));
  }

  @PostMapping("/{id}/comments")
  public ResponseEntity<IncidentCommentView> addComment(
      @RequestHeader("X-Environment-Id") UUID environmentId,
      @PathVariable UUID id,
      @RequestBody AddIncidentCommentRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(
            addComment.execute(
                new AddIncidentCommentCommand(
                    environmentId, id, request.content(), new UUID(0L, 0L))));
  }

  @DeleteMapping("/{id}/comments/{commentId}")
  public ResponseEntity<Void> deleteComment(
      @RequestHeader("X-Environment-Id") UUID environmentId,
      @PathVariable UUID id,
      @PathVariable UUID commentId) {
    deleteComment.execute(
        new DeleteIncidentCommentCommand(environmentId, id, commentId, new UUID(0L, 0L)));
    return ResponseEntity.noContent().build();
  }
}
