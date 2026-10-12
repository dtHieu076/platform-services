package com.workflowplatform.core.systemconfig.integration;

import com.workflowplatform.core.systemconfig.dto.request.SystemLogRequest;
import com.workflowplatform.core.systemconfig.dto.response.SystemLogPageResponse;

public interface SystemLogQueryPort {

  SystemLogPageResponse query(SystemLogRequest request);
}
