package com.workflowplatform.core.systemconfig.service.impl;

import com.workflowplatform.core.systemconfig.dto.request.SystemLogRequest;
import com.workflowplatform.core.systemconfig.dto.response.SystemLogPageResponse;
import com.workflowplatform.core.systemconfig.integration.SystemLogQueryPort;
import com.workflowplatform.core.systemconfig.service.SystemLogService;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SystemLogServiceImpl implements SystemLogService {

  private final SystemLogQueryPort port;

  @Override
  public SystemLogPageResponse query(SystemLogRequest request) {
    Objects.requireNonNull(request, "request");
    return port.query(request);
  }
}
