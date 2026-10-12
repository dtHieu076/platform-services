package com.workflowplatform.core.systemconfig.service;

import com.workflowplatform.core.systemconfig.dto.request.SystemLogRequest;
import com.workflowplatform.core.systemconfig.dto.response.SystemLogPageResponse;

public interface SystemLogService {

  SystemLogPageResponse query(SystemLogRequest request);
}
