package com.workflowplatform.core.systemconfig.application.mapper;

import com.workflowplatform.core.systemconfig.application.result.SystemConfigExportResult;
import java.time.Instant;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public final class SystemConfigExportViewMapper {
  public SystemConfigExportResult toResult(Map<String, Object> config, Instant exportedAt) {
    return new SystemConfigExportResult(config, exportedAt);
  }
}
