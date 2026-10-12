package com.workflowplatform.core.backgroundjob.dto.response;

import com.workflowplatform.core.backgroundjob.entity.enums.BackgroundJobType;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Response nội bộ — trả về cho worker khi claim job thành công. Không expose qua HTTP controller.
 */
public record ClaimedBackgroundJobResponse(
    UUID id, BackgroundJobType type, Map<String, Object> payload, UUID createdBy) {

  public ClaimedBackgroundJobResponse {
    payload = Collections.unmodifiableMap(new LinkedHashMap<>(payload));
  }
}
