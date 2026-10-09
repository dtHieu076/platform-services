package com.workflowplatform.core.systemconfig.infrastructure.logging;

import com.workflowplatform.core.systemconfig.application.port.out.SystemLogQueryPort;
import com.workflowplatform.core.systemconfig.application.query.SystemLogQuery;
import com.workflowplatform.core.systemconfig.application.view.SystemLogPage;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public final class HttpSystemLogQueryAdapter implements SystemLogQueryPort {
  @Override
  public SystemLogPage query(SystemLogQuery query) {
    return new SystemLogPage(List.of(), 0, query.safePage(), query.safePageSize());
  }
}
