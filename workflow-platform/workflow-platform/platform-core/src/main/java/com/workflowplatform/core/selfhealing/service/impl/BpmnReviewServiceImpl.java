package com.workflowplatform.core.selfhealing.service.impl;

import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionEntity;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionVersionEntity;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionVersionRepository;
import com.workflowplatform.core.selfhealing.agents.bpmnreview.runner.BpmnReviewAnalyzer;
import com.workflowplatform.core.selfhealing.api.dto.BpmnReviewContracts.BpmnFindingResponse;
import com.workflowplatform.core.selfhealing.api.dto.BpmnReviewContracts.BpmnReviewResponse;
import com.workflowplatform.core.selfhealing.domain.bpmn.entity.BpmnFindingEntity;
import com.workflowplatform.core.selfhealing.domain.bpmn.entity.BpmnReviewEntity;
import com.workflowplatform.core.selfhealing.domain.bpmn.enums.BpmnReviewStatus;
import com.workflowplatform.core.selfhealing.domain.bpmn.enums.BpmnReviewTrigger;
import com.workflowplatform.core.selfhealing.repository.BpmnFindingRepository;
import com.workflowplatform.core.selfhealing.repository.BpmnReviewRepository;
import com.workflowplatform.core.selfhealing.service.BpmnReviewService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class BpmnReviewServiceImpl implements BpmnReviewService {

  private static final List<BpmnReviewTrigger> ERROR_TRIGGERS =
      List.of(
          BpmnReviewTrigger.VALIDATE_FAILED,
          BpmnReviewTrigger.DEPLOY_FAILED,
          BpmnReviewTrigger.SYNTAX_ERROR);

  private static final long STALE_MINUTES = 10;
  private final BpmnReviewRepository reviews;
  private final BpmnFindingRepository findings;
  private final ProcessDefinitionVersionRepository versions;
  private final ProcessDefinitionRepository definitions;
  private final BpmnReviewAnalyzer analyzer;
  private final ClockPort clock;
  private final TransactionTemplate tx;

  @Override
  public BpmnReviewResponse triggerReview(UUID envId, UUID versionId, UUID actorId) {
    var existing =
        reviews.findFirstByProcessDefinitionVersionIdAndCompletedAtIsNullOrderByCreatedAtDesc(
            versionId);
    if (existing.isPresent()) {
      BpmnReviewEntity review = existing.get();
      if (!review.isStaleSince(clock.now(), STALE_MINUTES))
        return toReviewResponse(review, List.of());
      markStaleFailed(review.getId());
    }
    ProcessDefinitionVersionEntity version =
        versions
            .findById(versionId)
            .orElseThrow(() ->
                BusinessException.of(
                    ErrorCode.VALIDATION_ERROR, "Version not found: " + versionId));
    ProcessDefinitionEntity definition =
        definitions
            .findById(version.getProcessDefinitionId())
            .orElseThrow(
                () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Definition not found"));
    if (!definition.getEnvironmentId().equals(envId))
      throw BusinessException.of(
          ErrorCode.ACCESS_DENIED, "Version does not belong to current environment");
    UUID reviewId =
        tx.execute(status ->
            reviews
                .save(
                    BpmnReviewEntity.createPending(
                        envId,
                        definition.getId(),
                        versionId,
                        version.getVersionNumber(),
                        BpmnReviewTrigger.MANUAL,
                        clock.now()))
                .getId());
    analyzer.analyze(reviewId);
    BpmnReviewEntity finalReview = reviews.findById(reviewId).orElseThrow();
    return toReviewResponse(finalReview, loadFindings(finalReview.getId()));
  }

  @Override
  @Transactional(readOnly = true)
  public BpmnReviewResponse getReview(UUID envId, UUID reviewId) {
    BpmnReviewEntity review = loadReviewForEnv(envId, reviewId);
    return toReviewResponse(review, loadFindings(review.getId()));
  }

  @Override
  @Transactional(readOnly = true)
  public List<BpmnReviewResponse> listByVersion(UUID envId, UUID versionId) {
    return reviews
        .findByEnvironmentIdAndProcessDefinitionVersionIdOrderByCreatedAtDesc(envId, versionId)
        .stream()
        .map(r -> toReviewResponse(r, List.of()))
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public List<BpmnReviewResponse> listErrorReviews(UUID envId, int limit) {
    int safeLimit = Math.max(1, Math.min(limit, 100));
    return reviews
        .findByEnvironmentIdAndTriggerInOrderByCreatedAtDesc(
            envId, ERROR_TRIGGERS, PageRequest.of(0, safeLimit))
        .stream()
        .map(r -> toReviewResponse(r, loadFindings(r.getId())))
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public List<BpmnFindingResponse> listFindings(UUID envId, UUID reviewId) {
    loadReviewForEnv(envId, reviewId);
    return loadFindings(reviewId).stream().map(this::toFindingResponse).toList();
  }

  @Override
  @Transactional
  public BpmnFindingResponse acceptFinding(UUID envId, UUID findingId, UUID actorId, String note) {
    BpmnFindingEntity finding = loadFindingForEnv(envId, findingId);
    finding.accept(actorId, note, clock.now());
    return toFindingResponse(findings.save(finding));
  }

  @Override
  @Transactional
  public BpmnFindingResponse dismissFinding(UUID envId, UUID findingId, UUID actorId, String note) {
    BpmnFindingEntity finding = loadFindingForEnv(envId, findingId);
    finding.dismiss(actorId, note, clock.now());
    return toFindingResponse(findings.save(finding));
  }

  private void markStaleFailed(UUID reviewId) {
    tx.executeWithoutResult(status ->
        reviews
            .findById(reviewId)
            .ifPresent(r -> {
              if (r.getStatus() == BpmnReviewStatus.RUNNING) {
                r.fail("stale review timeout", clock.now());
                reviews.save(r);
              }
            }));
  }

  private BpmnReviewEntity loadReviewForEnv(UUID envId, UUID reviewId) {
    BpmnReviewEntity review =
        reviews
            .findById(reviewId)
            .orElseThrow(() ->
                BusinessException.of(ErrorCode.VALIDATION_ERROR, "Review not found: " + reviewId));
    if (!review.getEnvironmentId().equals(envId))
      throw BusinessException.of(ErrorCode.ACCESS_DENIED, "Review not in environment");
    return review;
  }

  private BpmnFindingEntity loadFindingForEnv(UUID envId, UUID findingId) {
    BpmnFindingEntity finding =
        findings
            .findById(findingId)
            .orElseThrow(() ->
                BusinessException.of(
                    ErrorCode.VALIDATION_ERROR, "Finding not found: " + findingId));
    loadReviewForEnv(envId, finding.getReviewId());
    return finding;
  }

  private List<BpmnFindingEntity> loadFindings(UUID reviewId) {
    return findings.findByReviewIdOrderByPriorityAscCreatedAtAsc(reviewId);
  }

  private BpmnReviewResponse toReviewResponse(BpmnReviewEntity r, List<BpmnFindingEntity> list) {
    int open = 0, accepted = 0, dismissed = 0;
    for (BpmnFindingEntity f : list) {
      switch (f.getReviewStatus()) {
        case OPEN -> open++;
        case ACCEPTED -> accepted++;
        case DISMISSED -> dismissed++;
      }
    }
    List<BpmnFindingResponse> responses = list.stream().map(this::toFindingResponse).toList();
    return new BpmnReviewResponse(
        r.getId(),
        r.getEnvironmentId(),
        r.getProcessDefinitionId(),
        r.getProcessDefinitionVersionId(),
        r.getBpmnProcessKey(),
        r.getErrorContextJson(),
        r.getVersionNumber(),
        r.getStatus().name(),
        r.getTrigger().name(),
        r.getSummary(),
        r.getErrorMessage(),
        r.getTokensPrompt(),
        r.getTokensCompletion(),
        responses.size(),
        open,
        accepted,
        dismissed,
        responses,
        r.getCreatedAt(),
        r.getStartedAt(),
        r.getCompletedAt(),
        r.getUpdatedAt());
  }

  private BpmnFindingResponse toFindingResponse(BpmnFindingEntity f) {
    return new BpmnFindingResponse(
        f.getId(),
        f.getReviewId(),
        f.getRuleId(),
        f.getSeverity().name(),
        f.getElementId(),
        f.getElementName(),
        f.getTitle(),
        f.getImpact(),
        f.getSuggestedPatch(),
        f.getConfidence(),
        f.getPriority(),
        f.getReviewStatus().name(),
        f.getReviewedBy(),
        f.getReviewedAt(),
        f.getReviewNote(),
        f.getCreatedAt());
  }
}
