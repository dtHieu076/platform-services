package com.workflowplatform.core.auditlog.application.usecase;

import com.workflowplatform.core.auditlog.application.port.in.ExportAuditLogsUseCase;
import com.workflowplatform.core.auditlog.application.port.out.AuditLogQueryPort;
import com.workflowplatform.core.auditlog.application.query.ExportAuditLogsQuery;
import com.workflowplatform.core.auditlog.application.result.AuditLogDetailView;
import com.workflowplatform.core.auditlog.application.result.AuditLogExportView;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExportAuditLogsHandler implements ExportAuditLogsUseCase {

  private static final String CSV_HEADER =
      "id,createdAt,actorType,actorUserId,actorServiceId,actorName,action,resourceType,resourceId,resourceName,ipAddress,requestId,reason\n";

  private final AuditLogQueryPort queryPort;

  public AuditLogExportView execute(ExportAuditLogsQuery query) {

    List<AuditLogDetailView> rows = queryPort.exportRows(query);

    StringBuilder csv = new StringBuilder("\uFEFF").append(CSV_HEADER);

    for (AuditLogDetailView r : rows) {
      csv.append(escape(r.id()))
          .append(',')
          .append(
              escape(
                  r.createdAt() == null
                      ? null
                      : DateTimeFormatter.ISO_INSTANT.format(r.createdAt())))
          .append(',')
          .append(escape(r.actorType()))
          .append(',')
          .append(escape(r.actorUserId()))
          .append(',')
          .append(escape(r.actorServiceId()))
          .append(',')
          .append(escape(r.actorName()))
          .append(',')
          .append(escape(r.action()))
          .append(',')
          .append(escape(r.resourceType()))
          .append(',')
          .append(escape(r.resourceId()))
          .append(',')
          .append(escape(r.resourceName()))
          .append(',')
          .append(escape(r.ipAddress()))
          .append(',')
          .append(escape(r.requestId()))
          .append(',')
          .append(escape(r.reason()))
          .append('\n');
    }
    return new AuditLogExportView(
        csv.toString().getBytes(StandardCharsets.UTF_8),
        "audit-logs.csv",
        "text/csv;charset=UTF-8");
  }

  private String escape(Object value) {
    if (value == null) return "";
    String s = String.valueOf(value).replace("\"", "\"\"");
    return "\"" + s + "\"";
  }
}
