package com.workflowplatform.core.systemconfig.integration.adapter;

import com.workflowplatform.core.systemconfig.dto.request.SystemLogRequest;
import com.workflowplatform.core.systemconfig.dto.response.SystemLogPageResponse;
import com.workflowplatform.core.systemconfig.integration.SystemLogQueryPort;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class HttpSystemLogQueryAdapter implements SystemLogQueryPort {

  @Override
  public SystemLogPageResponse query(SystemLogRequest request) {
    // Code cũ giữ nguyên — placeholder trả empty page
    return new SystemLogPageResponse(List.of(), 0, request.safePage(), request.safePageSize());
  }
}
