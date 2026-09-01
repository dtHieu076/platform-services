package com.workflowplatform.core.incident.interfaces.rest;

import com.workflowplatform.core.incident.application.command.*;
import com.workflowplatform.core.incident.application.port.in.*;
import com.workflowplatform.core.incident.application.query.*;
import com.workflowplatform.core.incident.interfaces.rest.request.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/v1/incidents")
public class IncidentController {
  private final ListIncidentsUseCase list; private final GetIncidentByIdUseCase get; private final RetryIncidentUseCase retry; private final BulkRetryIncidentUseCase bulkRetry; private final ResolveIncidentUseCase resolve; private final AddIncidentCommentUseCase addComment; private final DeleteIncidentCommentUseCase deleteComment; private final ListIncidentCommentsUseCase comments;
  public IncidentController(ListIncidentsUseCase list, GetIncidentByIdUseCase get, RetryIncidentUseCase retry, BulkRetryIncidentUseCase bulkRetry, ResolveIncidentUseCase resolve, AddIncidentCommentUseCase addComment, DeleteIncidentCommentUseCase deleteComment, ListIncidentCommentsUseCase comments){this.list=list;this.get=get;this.retry=retry;this.bulkRetry=bulkRetry;this.resolve=resolve;this.addComment=addComment;this.deleteComment=deleteComment;this.comments=comments;}
  @GetMapping public ResponseEntity<?> list(@RequestHeader("X-Environment-Id") UUID environmentId,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int pageSize,@RequestParam(required=false) String status,@RequestParam(required=false) UUID processDefinitionId,@RequestParam(required=false) UUID topicId,@RequestParam(required=false) String incidentType,@RequestParam(required=false) Instant createdAfter,@RequestParam(required=false) Instant createdBefore,@RequestParam(defaultValue="createdAt") String sortBy,@RequestParam(defaultValue="desc") String sortDir){return ResponseEntity.ok(list.execute(new ListIncidentsQuery(environmentId,page,pageSize,status,processDefinitionId,topicId,incidentType,createdAfter,createdBefore,sortBy,sortDir)));}
  @GetMapping("/{id}") public ResponseEntity<?> get(@RequestHeader("X-Environment-Id") UUID environmentId,@PathVariable UUID id){return ResponseEntity.ok(get.execute(new GetIncidentByIdQuery(environmentId,id)));}
  @PostMapping("/{id}/retry") public ResponseEntity<?> retry(@RequestHeader("X-Environment-Id") UUID environmentId,@PathVariable UUID id,@RequestBody RetryIncidentRequest r){return ResponseEntity.ok(retry.execute(new RetryIncidentCommand(environmentId,id,r.note(),new UUID(0L,0L))));}
  @PostMapping("/bulk-retry") public ResponseEntity<?> bulkRetry(@RequestHeader("X-Environment-Id") UUID environmentId,@RequestBody BulkRetryIncidentRequest r){return ResponseEntity.accepted().body(bulkRetry.execute(new BulkRetryIncidentCommand(environmentId,r.status(),r.processDefinitionId(),r.topicId(),r.incidentType(),r.createdAfter(),r.createdBefore(),r.note(),new UUID(0L,0L))));}
  @PostMapping("/{id}/resolve") public ResponseEntity<?> resolve(@RequestHeader("X-Environment-Id") UUID environmentId,@PathVariable UUID id,@RequestBody ResolveIncidentRequest r){return ResponseEntity.ok(resolve.execute(new ResolveIncidentCommand(environmentId,id,r.resolutionNote(),new UUID(0L,0L))));}
  @GetMapping("/{id}/comments") public ResponseEntity<?> comments(@RequestHeader("X-Environment-Id") UUID environmentId,@PathVariable UUID id){return ResponseEntity.ok(comments.execute(new ListIncidentCommentsQuery(environmentId,id)));}
  @PostMapping("/{id}/comments") public ResponseEntity<?> addComment(@RequestHeader("X-Environment-Id") UUID environmentId,@PathVariable UUID id,@RequestBody AddIncidentCommentRequest r){return ResponseEntity.status(HttpStatus.CREATED).body(addComment.execute(new AddIncidentCommentCommand(environmentId,id,r.content(),new UUID(0L,0L))));}
  @DeleteMapping("/{id}/comments/{commentId}") public ResponseEntity<?> deleteComment(@RequestHeader("X-Environment-Id") UUID environmentId,@PathVariable UUID id,@PathVariable UUID commentId){deleteComment.execute(new DeleteIncidentCommentCommand(environmentId,id,commentId,new UUID(0L,0L))); return ResponseEntity.noContent().build();}
}
