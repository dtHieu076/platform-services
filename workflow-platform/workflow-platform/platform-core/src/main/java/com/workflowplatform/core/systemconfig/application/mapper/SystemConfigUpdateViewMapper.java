package com.workflowplatform.core.systemconfig.application.mapper;

import com.workflowplatform.core.systemconfig.application.result.SystemConfigUpdateResult;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class SystemConfigUpdateViewMapper {
  public SystemConfigUpdateResult toResult(
      List<String> updatedKeys,
      SystemConfigUpdateResult.ConnectionTestResult connectionTestResult,
      UUID updatedBy,
      Instant updatedAt) {
    return new SystemConfigUpdateResult(updatedKeys, connectionTestResult, updatedBy, updatedAt);
  }
}
