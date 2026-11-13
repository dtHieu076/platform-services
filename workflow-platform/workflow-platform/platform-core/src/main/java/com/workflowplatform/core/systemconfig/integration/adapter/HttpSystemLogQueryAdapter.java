package com.workflowplatform.core.systemconfig.integration.adapter;

import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.SystemLogPageResponse;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.SystemLogRequest;
import com.workflowplatform.core.systemconfig.integration.SystemLogQueryPort;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class HttpSystemLogQueryAdapter implements SystemLogQueryPort {

  @Override
  public SystemLogPageResponse query(SystemLogRequest request) {
    return new SystemLogPageResponse(List.of(), 0, request.safePage(), request.safePageSize());
  }
}
