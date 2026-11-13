package com.workflowplatform.core.selfhealing.service;

import com.workflowplatform.core.selfhealing.api.dto.FailureContracts.FailureDetailResponse;
import com.workflowplatform.core.selfhealing.api.dto.FailureContracts.FailureListItemResponse;
import com.workflowplatform.core.selfhealing.api.dto.FailureContracts.FailureSummaryResponse;
import com.workflowplatform.core.selfhealing.api.dto.FailureContracts.ListFailuresRequest;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureTransitionEntity;
import java.util.List;
import java.util.UUID;

public interface FailureQueryService {

  PagedFailures list(UUID environmentId, ListFailuresRequest req);

  /** Aggregated counts cho dashboard stat card ở Failure Inbox. */
  FailureSummaryResponse summary(UUID environmentId);

  FailureDetailResponse detail(UUID environmentId, UUID failureId);

  List<FailureTransitionEntity> transitions(UUID environmentId, UUID failureId);

  record PagedFailures(
      List<FailureListItemResponse> items, long totalItems, int page, int pageSize) {
    public PagedFailures {
      items = items == null ? List.of() : List.copyOf(items);
    }
  }
}
