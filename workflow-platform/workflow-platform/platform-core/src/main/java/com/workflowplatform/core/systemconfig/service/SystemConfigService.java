package com.workflowplatform.core.systemconfig.service;

import com.workflowplatform.core.systemconfig.dto.request.ExportSystemConfigRequest;
import com.workflowplatform.core.systemconfig.dto.request.RestoreSystemConfigRequest;
import com.workflowplatform.core.systemconfig.dto.request.UpdateSystemConfigRequest;
import com.workflowplatform.core.systemconfig.dto.response.SystemConfigExportResponse;
import com.workflowplatform.core.systemconfig.dto.response.SystemConfigRestoreResponse;
import com.workflowplatform.core.systemconfig.dto.response.SystemConfigUpdateResponse;
import java.util.Optional;
import java.util.UUID;

public interface SystemConfigService {

  SystemConfigUpdateResponse update(
      UUID environmentId, UpdateSystemConfigRequest request, UUID actorId);

  SystemConfigExportResponse export(UUID environmentId, ExportSystemConfigRequest request);

  SystemConfigRestoreResponse restore(
      UUID environmentId, RestoreSystemConfigRequest request, UUID actorId);

  /**
   * Đọc global config value theo key (environmentId = null). Cross-module: authentication module
   * dùng để đọc SSO config.
   */
  Optional<String> getGlobalValue(String key);
}
