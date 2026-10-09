package com.workflowplatform.core.auditlog.application.usecase;

import com.workflowplatform.core.auditlog.application.port.in.ListAuditLogsUseCase;
import com.workflowplatform.core.auditlog.application.port.out.AuditLogQueryPort;
import com.workflowplatform.core.auditlog.application.query.ListAuditLogsQuery;
import com.workflowplatform.core.auditlog.application.result.AuditLogPageView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public final class ListAuditLogsHandler implements ListAuditLogsUseCase {

  private final AuditLogQueryPort queryPort;

  public AuditLogPageView execute(ListAuditLogsQuery query) {
    return queryPort.list(query);
  }
}
