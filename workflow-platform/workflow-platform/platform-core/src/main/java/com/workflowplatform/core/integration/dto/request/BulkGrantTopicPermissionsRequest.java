package com.workflowplatform.core.integration.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;

/**
 * Request cấp quyền topic hàng loạt cho service.
 *
 * <p>Cap ở 100 topic/request để tránh 1 request làm nghẽn transaction.
 */
public record BulkGrantTopicPermissionsRequest(
    @NotEmpty(message = "topicIds must not be empty")
        @Size(max = 100, message = "topicIds must not exceed 100 items per request")
        @NotNull
        Set<UUID> topicIds) {

  public BulkGrantTopicPermissionsRequest {
    topicIds = topicIds == null ? Set.of() : Set.copyOf(topicIds);
  }
}
