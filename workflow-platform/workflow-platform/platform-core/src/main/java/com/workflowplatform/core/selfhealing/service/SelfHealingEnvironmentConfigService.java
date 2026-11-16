package com.workflowplatform.core.selfhealing.service;

import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.FeatureFlagResponse;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.PerformanceAlertConfigDto;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.PolicyConfigResponse;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.RedactionConfigResponse;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.UpdateFeatureFlagRequest;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.UpdatePolicyConfigRequest;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.UpdateRedactionConfigRequest;
import com.workflowplatform.core.selfhealing.domain.platform.entity.SelfHealingEnvironmentConfigEntity;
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

  PerformanceAlertConfigDto getPerformanceAlertConfig(UUID environmentId);

  PerformanceAlertConfigDto updatePerformanceAlertConfig(
      UUID environmentId, PerformanceAlertConfigDto req);

  ConfigContracts.AutonomyProgressionResponse getAutonomyProgression(UUID environmentId);

  ConfigContracts.AutonomyProgressionResponse updateAutonomyLevel(UUID environmentId, int level);
}
