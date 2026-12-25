package com.workflowplatform.core.processinstance;

import com.workflowplatform.core.processinstance.dto.request.BulkTerminatePreviewRequest;
import com.workflowplatform.core.processinstance.dto.request.BulkTerminateRequest;
import com.workflowplatform.core.processinstance.dto.request.GetProcessInstanceDetailRequest;
import com.workflowplatform.core.processinstance.dto.request.GetProcessInstanceTimelineRequest;
import com.workflowplatform.core.processinstance.dto.request.ListProcessInstancesRequest;
import com.workflowplatform.core.processinstance.dto.request.MoveTokenRequest;
import com.workflowplatform.core.processinstance.dto.request.StartProcessInstanceRequest;
import com.workflowplatform.core.processinstance.dto.request.TerminateProcessInstanceRequest;
import com.workflowplatform.core.processinstance.dto.request.UpdateVariableRequest;
import com.workflowplatform.core.processinstance.dto.response.BpmnTargetElementResponse;
import com.workflowplatform.core.processinstance.dto.response.BulkTerminatePreviewResponse;
import com.workflowplatform.core.processinstance.dto.response.BulkTerminateResultResponse;
import com.workflowplatform.core.processinstance.dto.response.MoveTokenResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceDetailResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceHistoryResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceListItemResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstancePageResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceSummaryResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceTimelineResponse;
import com.workflowplatform.core.processinstance.dto.response.VariableHistoryResponse;
import com.workflowplatform.core.processinstance.dto.response.VariableOverrideResponse;
import com.workflowplatform.core.processinstance.service.ProcessInstanceCommandService;
import com.workflowplatform.core.processinstance.service.ProcessInstanceQueryService;
import com.workflowplatform.core.processinstance.service.ProcessInstanceTimelineService;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.shared.web.PageResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/process-instances")
public class ProcessInstanceController {

  private final ProcessInstanceCommandService commandService;
  private final ProcessInstanceQueryService queryService;
  private final ProcessInstanceTimelineService timelineService;
  private final EnvironmentResolver environmentResolver;
  private final ActorContextPort actorContext;

  // ============================================================
  // COMMAND — START
  // ============================================================

  @PostMapping
  public ResponseEntity<ApiResponse<ProcessInstanceResponse>> start(
      @RequestHeader("X-Environment") String environment,
      @Valid @RequestBody StartProcessInstanceRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    ProcessInstanceResponse response = commandService.start(environmentId, request);
    return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
  }

  // ============================================================
  // COMMAND — SUSPEND / RESUME / TERMINATE
  // ============================================================

  @PostMapping("/{id}/suspend")
  public ResponseEntity<ApiResponse<ProcessInstanceResponse>> suspend(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    UUID actorId = currentActorId();
    return ResponseEntity.ok(
        ApiResponse.success(commandService.suspend(environmentId, id, actorId)));
  }

  @PostMapping("/{id}/resume")
  public ResponseEntity<ApiResponse<ProcessInstanceResponse>> resume(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    UUID actorId = currentActorId();
    return ResponseEntity.ok(
        ApiResponse.success(commandService.resume(environmentId, id, actorId)));
  }

  @PostMapping("/{id}/terminate")
  public ResponseEntity<ApiResponse<ProcessInstanceResponse>> terminate(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody TerminateProcessInstanceRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    UUID actorId = currentActorId();
    return ResponseEntity.ok(
        ApiResponse.success(commandService.terminate(environmentId, id, request, actorId)));
  }

  // ============================================================
  // COMMAND — BULK TERMINATE
  // ============================================================

  @PostMapping("/bulk-terminate/preview")
  public ResponseEntity<ApiResponse<BulkTerminatePreviewResponse>> previewBulkTerminate(
      @RequestHeader("X-Environment") String environment,
      @RequestBody BulkTerminatePreviewRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(commandService.previewBulkTerminate(environmentId, request)));
  }

  @PostMapping("/bulk-terminate")
  public ResponseEntity<ApiResponse<BulkTerminateResultResponse>> bulkTerminate(
      @RequestHeader("X-Environment") String environment,
      @RequestBody BulkTerminateRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    UUID actorId = currentActorId();
    return ResponseEntity.accepted()
        .body(ApiResponse.success(commandService.bulkTerminate(environmentId, request, actorId)));
  }

  // ============================================================
  // COMMAND — VARIABLE / TOKEN
  // ============================================================

  @PutMapping("/{id}/variables")
  public ResponseEntity<ApiResponse<VariableOverrideResponse>> updateVariable(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody UpdateVariableRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    UUID actorId = currentActorId();
    return ResponseEntity.ok(
        ApiResponse.success(commandService.updateVariable(environmentId, id, request, actorId)));
  }

  @PostMapping("/{id}/move-token")
  public ResponseEntity<ApiResponse<MoveTokenResponse>> moveToken(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody MoveTokenRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    UUID actorId = currentActorId();
    return ResponseEntity.ok(
        ApiResponse.success(commandService.moveToken(environmentId, id, request, actorId)));
  }

  // ============================================================
  // QUERY — LIST / DETAIL / SUMMARY
  // ============================================================

  @GetMapping
  public ResponseEntity<PageResponse<ProcessInstanceListItemResponse>> list(
      @RequestHeader("X-Environment") String environment,
      @ModelAttribute ListProcessInstancesRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    ProcessInstancePageResponse page = queryService.list(environmentId, request, actor);

    return ResponseEntity.ok(
        PageResponse.of(page.items(), page.page(), page.pageSize(), page.totalItems()));
  }

  @GetMapping("/{id}")
  public ResponseEntity<ApiResponse<ProcessInstanceDetailResponse>> detail(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @ModelAttribute GetProcessInstanceDetailRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();
    return ResponseEntity.ok(
        ApiResponse.success(queryService.detail(environmentId, id, request, actor)));
  }

  @GetMapping("/{id}/summary")
  public ResponseEntity<ApiResponse<ProcessInstanceSummaryResponse>> summary(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();
    return ResponseEntity.ok(ApiResponse.success(queryService.summary(environmentId, id, actor)));
  }

  // ============================================================
  // QUERY — BPMN / TARGET ELEMENTS
  // ============================================================

  @GetMapping(value = "/{id}/bpmn", produces = MediaType.APPLICATION_XML_VALUE)
  public ResponseEntity<String> bpmn(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();
    String xml = queryService.streamBpmn(environmentId, id, actor);
    return ResponseEntity.ok().contentType(MediaType.APPLICATION_XML).body(xml);
  }

  @GetMapping("/{id}/target-elements")
  public ResponseEntity<ApiResponse<List<BpmnTargetElementResponse>>> targetElements(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(ApiResponse.success(queryService.targetElements(environmentId, id)));
  }

  // ============================================================
  // QUERY — HISTORY / TIMELINE
  // ============================================================

  @GetMapping("/{id}/history")
  public ResponseEntity<ApiResponse<ProcessInstanceHistoryResponse>> history(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();
    return ResponseEntity.ok(ApiResponse.success(queryService.history(environmentId, id, actor)));
  }

  @GetMapping("/{id}/history/variables")
  public ResponseEntity<PageResponse<VariableHistoryResponse>> variableHistory(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize,
      @RequestParam(defaultValue = "changedAt") String sortBy,
      @RequestParam(defaultValue = "desc") String sortDir) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    // Reuse dữ liệu Variable History hiện có.
    ProcessInstanceHistoryResponse history = queryService.history(environmentId, id, actor);

    List<VariableHistoryResponse> items = new ArrayList<>(history.variableHistory());

    // Hiện tại hỗ trợ sắp xếp theo changedAt.
    Comparator<VariableHistoryResponse> comparator =
        Comparator.comparing(
            VariableHistoryResponse::changedAt,
            "asc".equalsIgnoreCase(sortDir)
                ? Comparator.nullsLast(Comparator.naturalOrder())
                : Comparator.nullsLast(Comparator.reverseOrder()));

    items.sort(comparator);

    // Giới hạn phân trang để tránh truy vấn quá lớn.
    int safePage = Math.max(1, page);
    int safePageSize = Math.min(100, Math.max(1, pageSize));

    long offset = (long) (safePage - 1) * safePageSize;

    int fromIndex = (int) Math.min(offset, items.size());
    int toIndex = Math.min(fromIndex + safePageSize, items.size());

    List<VariableHistoryResponse> content = items.subList(fromIndex, toIndex);

    return ResponseEntity.ok(PageResponse.of(content, safePage, safePageSize, items.size()));
  }

  @GetMapping("/{id}/timeline")
  public ResponseEntity<ApiResponse<ProcessInstanceTimelineResponse>> timeline(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @ModelAttribute GetProcessInstanceTimelineRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(timelineService.query(environmentId, id, request)));
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private UUID currentActorId() {
    return actorContext.requireCurrentActor().id();
  }
}
