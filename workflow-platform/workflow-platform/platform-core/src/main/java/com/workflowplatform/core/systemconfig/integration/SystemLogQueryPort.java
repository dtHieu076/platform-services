package com.workflowplatform.core.systemconfig.integration;

import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.SystemLogPageResponse;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.SystemLogRequest;

public interface SystemLogQueryPort {

  SystemLogPageResponse query(SystemLogRequest request);
}
