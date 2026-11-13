package com.workflowplatform.core.systemconfig.service;

import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.SystemLogPageResponse;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.SystemLogRequest;
import com.workflowplatform.core.systemconfig.integration.SystemLogQueryPort;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SystemLogService {

  private final SystemLogQueryPort port;

  public SystemLogPageResponse query(SystemLogRequest request) {
    Objects.requireNonNull(request, "request");
    return port.query(request);
  }
}
