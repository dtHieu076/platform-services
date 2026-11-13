package com.workflowplatform.core.selfhealing.agents.bpmnreview.runner;

import com.workflowplatform.core.selfhealing.domain.bpmn.entity.BpmnReviewEntity;
import com.workflowplatform.core.selfhealing.domain.bpmn.enums.BpmnReviewStatus;
import com.workflowplatform.core.selfhealing.repository.BpmnReviewRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BpmnReviewRunner {

  private static final int BATCH_SIZE = 5;
  private final BpmnReviewRepository reviews;
  private final BpmnReviewAnalyzer analyzer;

  @Scheduled(fixedDelayString = "${platform.selfhealing.bpmn-review.runner.poll-ms:10000}")
  public void tick() {
    List<BpmnReviewEntity> pending =
        reviews.findTop5ByStatusOrderByCreatedAtAsc(BpmnReviewStatus.PENDING);
    for (BpmnReviewEntity review : pending) {
      try {
        analyzer.analyze(review.getId());
      } catch (Exception ex) {
        log.warn(
            "bpmn_review_runner_item_failed reviewId={} error={}",
            review.getId(),
            ex.getMessage());
      }
    }
  }
}
