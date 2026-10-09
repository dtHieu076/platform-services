package com.workflowplatform.core.processinstance.interfaces.rest;

import com.workflowplatform.core.processinstance.application.command.*;
import com.workflowplatform.core.processinstance.application.port.in.*;
import com.workflowplatform.core.processinstance.application.query.*;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceDetailView;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceHistoryView;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceListItemView;
import com.workflowplatform.core.processinstance.application.view.ProcessInstancePageView;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceSummaryView;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceTimelineView;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;
import com.workflowplatform.core.processinstance.interfaces.rest.mapper.ProcessInstanceDetailRestMapper;
import com.workflowplatform.core.processinstance.interfaces.rest.mapper.ProcessInstanceHistoryRestMapper;
import com.workflowplatform.core.processinstance.interfaces.rest.mapper.ProcessInstanceRestMapper;
import com.workflowplatform.core.processinstance.interfaces.rest.mapper.ProcessInstanceSummaryRestMapper;
import com.workflowplatform.core.processinstance.interfaces.rest.mapper.ProcessInstanceTimelineRestMapper;
import com.workflowplatform.core.processinstance.interfaces.rest.request.*;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import com.workflowplatform.core.shared.interfaces.rest.response.PageResponse;
import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/process-instances")
public class ProcessInstanceController {
  private final StartProcessInstanceUseCase start;
  private final ListProcessInstancesUseCase list;
  private final GetProcessInstanceDetailUseCase detail;
  private final SuspendProcessInstanceUseCase suspend;
  private final ResumeProcessInstanceUseCase resume;
  private final TerminateProcessInstanceUseCase terminate;
  private final PreviewBulkTerminateProcessInstancesUseCase previewBulk;
  private final BulkTerminateProcessInstancesUseCase bulk;
  private final GetProcessInstanceHistoryUseCase history;
  private final ProcessInstanceHistoryRestMapper historyMapper;
  private final UpdateProcessInstanceVariableUseCase variable;
  private final MoveProcessInstanceTokenUseCase move;
  private final ListBpmnTargetElementsUseCase targets;
  private final EnvironmentResolver environmentResolver;
  private final ActorContextPort actorContext;
  private final ProcessInstanceRestMapper mapper;
  private final GetProcessInstanceSummaryUseCase summary;
  private final StreamProcessInstanceBpmnUseCase bpmn;
  private final ProcessInstanceDetailRestMapper detailMapper;
  private final ProcessInstanceSummaryRestMapper summaryMapper;
  private final GetProcessInstanceTimelineUseCase timeline;
  private final ProcessInstanceTimelineRestMapper timelineMapper;

  @PostMapping
  public ResponseEntity<ApiResponse<ProcessInstanceView>> start(
      @RequestHeader("X-Environment") String environment,
      @RequestBody StartProcessInstanceRequest r) {

    UUID environmentId = environmentResolver.resolve(environment);

    ProcessInstanceView view =
        start.execute(
            new StartProcessInstanceCommand(
                environmentId,
                r.processKey(),
                r.variables(),
                r.businessKey(),
                r.callerReference()));

    return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(view));
  }

  @GetMapping
  public ResponseEntity<PageResponse<ProcessInstanceListItemView>> list(
      @RequestHeader("X-Environment") String environment,
      @ModelAttribute ListProcessInstancesRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    ListProcessInstancesQuery query = mapper.toQuery(environmentId, request, actor);
    ProcessInstancePageView view = list.execute(query);

    return ResponseEntity.ok(mapper.toPageResponse(view));
  }

  @GetMapping("/{id}")
  public ResponseEntity<ApiResponse<ProcessInstanceDetailView>> detail(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestParam(defaultValue = "true") boolean includeVariables,
      @RequestParam(defaultValue = "true") boolean includeActiveElements) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    var query =
        detailMapper.toQuery(environmentId, id, includeVariables, includeActiveElements, actor);

    var view = detail.execute(query);

    return ResponseEntity.ok(ApiResponse.success(view));
  }

  @GetMapping("/{id}/summary")
  public ResponseEntity<ApiResponse<ProcessInstanceSummaryView>> summary(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    var query = summaryMapper.toQuery(environmentId, id, actor);
    var view = summary.execute(query);

    return ResponseEntity.ok(ApiResponse.success(view));
  }

  @GetMapping(value = "/{id}/bpmn", produces = MediaType.APPLICATION_XML_VALUE)
  public ResponseEntity<String> bpmn(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    var query =
        new StreamProcessInstanceBpmnQuery(
            environmentId, id, actor.teamScopeIds(), actor.isPlatformAdmin());

    String xml = bpmn.execute(query);

    return ResponseEntity.ok().contentType(MediaType.APPLICATION_XML).body(xml);
  }

  @PostMapping("/{id}/suspend")
  public ResponseEntity<?> suspend(
      @RequestHeader("X-Environment-Id") UUID environmentId, @PathVariable UUID id) {
    return ResponseEntity.ok(
        suspend.execute(new SuspendProcessInstanceCommand(environmentId, id, new UUID(0L, 0L))));
  }

  @PostMapping("/{id}/resume")
  public ResponseEntity<?> resume(
      @RequestHeader("X-Environment-Id") UUID environmentId, @PathVariable UUID id) {
    return ResponseEntity.ok(
        resume.execute(new ResumeProcessInstanceCommand(environmentId, id, new UUID(0L, 0L))));
  }

  @PostMapping("/{id}/terminate")
  public ResponseEntity<?> terminate(
      @RequestHeader("X-Environment-Id") UUID environmentId,
      @PathVariable UUID id,
      @RequestBody TerminateProcessInstanceRequest r) {
    return ResponseEntity.ok(
        terminate.execute(
            new TerminateProcessInstanceCommand(
                environmentId,
                id,
                r.reason(),
                r.notifyActiveWorkers(),
                r.confirm(),
                new UUID(0L, 0L))));
  }

  @PostMapping("/bulk-terminate/preview")
  public ResponseEntity<?> preview(
      @RequestHeader("X-Environment-Id") UUID environmentId,
      @RequestBody BulkTerminatePreviewRequest r) {
    return ResponseEntity.ok(
        previewBulk.execute(
            new PreviewBulkTerminateProcessInstancesCommand(
                environmentId,
                r.statuses(),
                r.processDefinitionId(),
                r.processKey(),
                r.businessKey(),
                r.startedByServiceId(),
                r.startedAfter(),
                r.startedBefore(),
                r.hasIncident())));
  }

  @PostMapping("/bulk-terminate")
  public ResponseEntity<?> bulk(
      @RequestHeader("X-Environment-Id") UUID environmentId,
      @RequestBody BulkTerminateProcessInstanceRequest r) {
    return ResponseEntity.accepted()
        .body(
            bulk.execute(
                new BulkTerminateProcessInstancesCommand(
                    environmentId,
                    r.statuses(),
                    r.processDefinitionId(),
                    r.processKey(),
                    r.businessKey(),
                    r.startedByServiceId(),
                    r.startedAfter(),
                    r.startedBefore(),
                    r.hasIncident(),
                    r.reason(),
                    r.confirm(),
                    r.notifyActiveWorkers(),
                    new UUID(0L, 0L))));
  }

  @GetMapping("/{id}/history")
  public ResponseEntity<ApiResponse<ProcessInstanceHistoryView>> history(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    var query = historyMapper.toQuery(environmentId, id, actor);
    var view = history.execute(query);

    return ResponseEntity.ok(ApiResponse.success(view));
  }

  @GetMapping("/{id}/timeline")
  public ResponseEntity<ApiResponse<ProcessInstanceTimelineView>> timeline(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestParam(required = false) Instant from,
      @RequestParam(required = false) Instant to,
      @RequestParam(required = false) List<String> eventTypes,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "50") int pageSize) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    var query =
        timelineMapper.toQuery(environmentId, id, from, to, eventTypes, page, pageSize, actor);

    var view = timeline.execute(query);

    return ResponseEntity.ok(ApiResponse.success(view));
  }

  @PutMapping("/{id}/variables")
  public ResponseEntity<?> variable(
      @RequestHeader("X-Environment-Id") UUID environmentId,
      @PathVariable UUID id,
      @RequestBody UpdateVariableRequest r) {
    return ResponseEntity.ok(
        variable.execute(
            new UpdateProcessInstanceVariableCommand(
                environmentId,
                id,
                r.variableName(),
                r.newValue(),
                r.scopeElementInstanceKey(),
                r.reason(),
                r.confirm(),
                new UUID(0L, 0L))));
  }

  @PostMapping("/{id}/move-token")
  public ResponseEntity<?> move(
      @RequestHeader("X-Environment-Id") UUID environmentId,
      @PathVariable UUID id,
      @RequestBody MoveTokenRequest r) {
    return ResponseEntity.ok(
        move.execute(
            new MoveProcessInstanceTokenCommand(
                environmentId,
                id,
                r.fromElementInstanceKey(),
                r.fromElementId(),
                r.toElementId(),
                r.cancelCurrentToken(),
                r.reason(),
                r.confirm(),
                new UUID(0L, 0L))));
  }

  @GetMapping("/{id}/target-elements")
  public ResponseEntity<?> targets(
      @RequestHeader("X-Environment-Id") UUID environmentId, @PathVariable UUID id) {
    return ResponseEntity.ok(targets.execute(new ListBpmnTargetElementsQuery(environmentId, id)));
  }
}
