package com.workflowplatform.core.selfhealing.api.controller;

import com.workflowplatform.core.selfhealing.agents.bpmnreview.patcher.BpmnPatchApplier;
import com.workflowplatform.core.selfhealing.agents.bpmnreview.patcher.BpmnPatchResult;
import com.workflowplatform.core.selfhealing.api.dto.BpmnReviewContracts.BpmnFindingResponse;
import com.workflowplatform.core.selfhealing.api.dto.BpmnReviewContracts.BpmnReviewResponse;
import com.workflowplatform.core.selfhealing.api.dto.BpmnReviewContracts.ReviewFindingRequest;
import com.workflowplatform.core.selfhealing.api.dto.response.FullPatchResponse;
import com.workflowplatform.core.selfhealing.service.BpmnReviewService;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/selfhealing/bpmn-review")
public class BpmnReviewController {

  private final BpmnReviewService service;
  private final BpmnPatchApplier patchApplier;
  private final EnvironmentResolver environments;
  private final ActorContextPort actors;

  @PostMapping("/versions/{versionId}/reviews")
  public ResponseEntity<ApiResponse<BpmnReviewResponse>> trigger(
      @RequestHeader("X-Environment") String env, @PathVariable UUID versionId) {
    return ResponseEntity.status(HttpStatus.ACCEPTED)
        .body(
            ApiResponse.success(
                service.triggerReview(environments.resolve(env), versionId, currentActorId())));
  }

  @PostMapping("/reviews/{reviewId}/preview-full-patch")
  public ResponseEntity<ApiResponse<FullPatchResponse>> previewFullPatch(
      @RequestHeader("X-Environment") String env, @PathVariable UUID reviewId) {
    UUID envId = environments.resolve(env);
    return ResponseEntity.ok(ApiResponse.success(patchApplier.previewFull(envId, reviewId)));
  }

  @GetMapping("/reviews/{reviewId}")
  public ResponseEntity<ApiResponse<BpmnReviewResponse>> get(
      @RequestHeader("X-Environment") String env, @PathVariable UUID reviewId) {
    return ResponseEntity.ok(
        ApiResponse.success(service.getReview(environments.resolve(env), reviewId)));
  }

  @GetMapping("/versions/{versionId}/reviews")
  public ResponseEntity<ApiResponse<List<BpmnReviewResponse>>> listByVersion(
      @RequestHeader("X-Environment") String env, @PathVariable UUID versionId) {
    return ResponseEntity.ok(
        ApiResponse.success(service.listByVersion(environments.resolve(env), versionId)));
  }

  @GetMapping("/errors")
  public ResponseEntity<ApiResponse<List<BpmnReviewResponse>>> listErrors(
      @RequestHeader("X-Environment") String env, @RequestParam(defaultValue = "50") int limit) {
    return ResponseEntity.ok(
        ApiResponse.success(service.listErrorReviews(environments.resolve(env), limit)));
  }

  @GetMapping("/reviews/{reviewId}/findings")
  public ResponseEntity<ApiResponse<List<BpmnFindingResponse>>> findings(
      @RequestHeader("X-Environment") String env, @PathVariable UUID reviewId) {
    return ResponseEntity.ok(
        ApiResponse.success(service.listFindings(environments.resolve(env), reviewId)));
  }

  @PostMapping("/findings/{findingId}/accept")
  public ResponseEntity<ApiResponse<BpmnFindingResponse>> accept(
      @RequestHeader("X-Environment") String env,
      @PathVariable UUID findingId,
      @RequestBody(required = false) ReviewFindingRequest request) {
    return ResponseEntity.ok(
        ApiResponse.success(
            service.acceptFinding(
                environments.resolve(env),
                findingId,
                currentActorId(),
                request == null ? null : request.note())));
  }

  @PostMapping("/findings/{findingId}/dismiss")
  public ResponseEntity<ApiResponse<BpmnFindingResponse>> dismiss(
      @RequestHeader("X-Environment") String env,
      @PathVariable UUID findingId,
      @RequestBody(required = false) ReviewFindingRequest request) {
    return ResponseEntity.ok(
        ApiResponse.success(
            service.dismissFinding(
                environments.resolve(env),
                findingId,
                currentActorId(),
                request == null ? null : request.note())));
  }

  @PostMapping("/findings/{findingId}/preview-patch")
  public ResponseEntity<ApiResponse<PreviewPatchResponse>> previewPatch(
      @RequestHeader("X-Environment") String env,
      @PathVariable UUID findingId,
      @RequestBody(required = false) PreviewPatchRequest body) {
    UUID envId = environments.resolve(env);
    String currentXml = body == null ? null : body.currentXml();
    BpmnPatchResult result =
        (currentXml != null && !currentXml.isBlank())
            ? patchApplier.preview(envId, findingId, currentXml)
            : patchApplier.preview(envId, findingId);

    return ResponseEntity.ok(
        ApiResponse.success(
            new PreviewPatchResponse(
                findingId,
                result.success(),
                result.newBpmnXml(),
                result.appliedOperations(),
                result.warnings(),
                result.error())));
  }

  public record PreviewPatchRequest(String currentXml) {}

  private UUID currentActorId() {
    return actors.findCurrentActor().map(ActorPrincipal::id).orElse(null);
  }

  public record PreviewPatchResponse(
      UUID findingId,
      boolean success,
      String newBpmnXml,
      List<String> appliedOperations,
      List<String> warnings,
      String error) {

    public PreviewPatchResponse {
      appliedOperations = appliedOperations == null ? List.of() : List.copyOf(appliedOperations);
      warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }
  }
}
