package com.workflowplatform.core.auditlog.application.usecase;

import com.workflowplatform.core.auditlog.application.port.in.GetAuditLogDetailUseCase;
import com.workflowplatform.core.auditlog.application.port.out.AuditLogQueryPort;
import com.workflowplatform.core.auditlog.application.query.GetAuditLogDetailQuery;
import com.workflowplatform.core.auditlog.application.result.AuditLogDetailView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetAuditLogDetailHandler implements GetAuditLogDetailUseCase {

  private final AuditLogQueryPort queryPort;

  public AuditLogDetailView execute(GetAuditLogDetailQuery query) {
    return queryPort.getDetail(query);
  }
}
