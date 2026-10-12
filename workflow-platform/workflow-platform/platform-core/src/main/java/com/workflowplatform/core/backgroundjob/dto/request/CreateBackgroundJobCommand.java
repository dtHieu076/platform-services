// dto/request/CreateBackgroundJobCommand.java
package com.workflowplatform.core.backgroundjob.dto.request;

import com.workflowplatform.core.backgroundjob.entity.enums.BackgroundJobType;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record CreateBackgroundJobCommand(
    BackgroundJobType jobType, Map<String, Object> payload, UUID createdBy) {

  public CreateBackgroundJobCommand {
    Objects.requireNonNull(jobType, "jobType");
    Objects.requireNonNull(payload, "payload");
    payload = Collections.unmodifiableMap(new LinkedHashMap<>(payload));
  }
}
