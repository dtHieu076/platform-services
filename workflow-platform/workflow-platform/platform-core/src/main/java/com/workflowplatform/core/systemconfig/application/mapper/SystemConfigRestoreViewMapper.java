package com.workflowplatform.core.systemconfig.application.mapper;

import com.workflowplatform.core.systemconfig.application.result.SystemConfigRestoreResult;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public final class SystemConfigRestoreViewMapper {
  public SystemConfigRestoreResult toResult(Map<String, Object> values) {
    return new SystemConfigRestoreResult(values);
  }
}
