package com.workflowplatform.core.selfhealing.service;

import com.workflowplatform.core.selfhealing.api.dto.BpmnReviewContracts.BpmnFindingResponse;
import com.workflowplatform.core.selfhealing.api.dto.BpmnReviewContracts.BpmnReviewResponse;
import java.util.List;
import java.util.UUID;

public interface BpmnReviewService {

  BpmnReviewResponse triggerReview(UUID envId, UUID versionId, UUID actorId);

  BpmnReviewResponse getReview(UUID envId, UUID reviewId);

  List<BpmnReviewResponse> listByVersion(UUID envId, UUID versionId);

  List<BpmnReviewResponse> listErrorReviews(UUID envId, int limit);

  List<BpmnFindingResponse> listFindings(UUID envId, UUID reviewId);

  BpmnFindingResponse acceptFinding(UUID envId, UUID findingId, UUID actorId, String note);

  BpmnFindingResponse dismissFinding(UUID envId, UUID findingId, UUID actorId, String note);
}
