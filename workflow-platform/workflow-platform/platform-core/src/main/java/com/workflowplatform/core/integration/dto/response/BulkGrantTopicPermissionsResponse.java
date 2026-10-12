package com.workflowplatform.core.integration.dto.response;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Kết quả cấp quyền topic hàng loạt.
 *
 * <p>Partial success: nếu một topic không cấp được (không tồn tại / inactive) thì các topic khác
 * vẫn được cấp, topic lỗi nằm trong {@link #failed()}.
 */
public record BulkGrantTopicPermissionsResponse(
    List<UUID> granted, List<UUID> skipped, List<FailedGrant> failed) {

  public BulkGrantTopicPermissionsResponse {
    granted = granted == null ? List.of() : List.copyOf(granted);
    skipped = skipped == null ? List.of() : List.copyOf(skipped);
    failed = failed == null ? List.of() : List.copyOf(failed);
  }

  public record FailedGrant(UUID topicId, String reason) {
    public FailedGrant {
      Objects.requireNonNull(topicId, "topicId");
      reason = reason == null || reason.isBlank() ? "UNKNOWN" : reason.trim();
    }
  }
}
