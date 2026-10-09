package com.workflowplatform.core.systemconfig.application.usecase;

import com.workflowplatform.core.systemconfig.application.port.in.QuerySystemLogsUseCase;
import com.workflowplatform.core.systemconfig.application.port.out.SystemLogQueryPort;
import com.workflowplatform.core.systemconfig.application.query.SystemLogQuery;
import com.workflowplatform.core.systemconfig.application.view.SystemLogPage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuerySystemLogsHandler implements QuerySystemLogsUseCase {
  private final SystemLogQueryPort port;

  public SystemLogPage execute(SystemLogQuery query) {
    return port.query(query);
  }
}
