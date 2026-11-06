package com.workflowplatform.core.selfhealing.service;

import com.workflowplatform.core.selfhealing.domain.entity.SelfHealingEnvironmentConfigEntity;
import com.workflowplatform.core.selfhealing.dto.request.UpdateFeatureFlagRequest;
import com.workflowplatform.core.selfhealing.dto.request.UpdatePolicyConfigRequest;
import com.workflowplatform.core.selfhealing.dto.request.UpdateRedactionConfigRequest;
import com.workflowplatform.core.selfhealing.dto.response.FeatureFlagResponse;
import com.workflowplatform.core.selfhealing.dto.response.PolicyConfigResponse;
import com.workflowplatform.core.selfhealing.dto.response.RedactionConfigResponse;

import java.util.UUID;

public interface SelfHealingEnvironmentConfigService {

  /** Trả về config hiện tại của env, tự tạo default nếu chưa có. */
  SelfHealingEnvironmentConfigEntity getOrCreate(UUID environmentId);

  PolicyConfigResponse getPolicy(UUID environmentId);

  PolicyConfigResponse updatePolicy(UUID environmentId, UpdatePolicyConfigRequest req);

  RedactionConfigResponse getRedaction(UUID environmentId);

  RedactionConfigResponse updateRedaction(UUID environmentId, UpdateRedactionConfigRequest req);

  FeatureFlagResponse getFeatureFlag(UUID environmentId);

  FeatureFlagResponse updateFeatureFlag(UUID environmentId, UpdateFeatureFlagRequest req);
}
