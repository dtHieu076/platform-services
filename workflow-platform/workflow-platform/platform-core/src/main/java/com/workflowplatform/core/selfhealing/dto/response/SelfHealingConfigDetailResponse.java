package com.workflowplatform.core.selfhealing.dto.response;

import java.util.List;

/**
 * Response gộp cho GET /api/v1/selfhealing/config/detail. Cung cấp đủ dữ liệu cho toàn bộ tab
 * Config trên FE.
 */
public record SelfHealingConfigDetailResponse(
    LlmProviderConfigResponse activeLlm,
    List<LlmProviderConfigResponse> llmProviders,
    PolicyConfigResponse policy,
    RedactionConfigResponse redaction,
    FeatureFlagResponse featureFlag) {
  public SelfHealingConfigDetailResponse {
    llmProviders = llmProviders == null ? List.of() : List.copyOf(llmProviders);
  }
}
