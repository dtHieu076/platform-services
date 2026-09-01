package com.workflowplatform.core.auditlog.interfaces.rest;

import com.workflowplatform.core.auditlog.application.port.in.ExportAuditLogsUseCase;
import com.workflowplatform.core.auditlog.application.port.in.GetAuditLogDetailUseCase;
import com.workflowplatform.core.auditlog.application.port.in.ListAuditLogsUseCase;
import com.workflowplatform.core.auditlog.application.query.GetAuditLogDetailQuery;
import com.workflowplatform.core.auditlog.interfaces.rest.mapper.AuditLogRestMapper;
import com.workflowplatform.core.auditlog.interfaces.rest.request.ExportAuditLogsRequest;
import com.workflowplatform.core.auditlog.interfaces.rest.request.ListAuditLogsRequest;
import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit-logs")
@Tag(name = "Audit Log", description = "APIs for querying the append-only administrative audit trail")
public class AuditLogController {
    private final ListAuditLogsUseCase listAuditLogs;
    private final GetAuditLogDetailUseCase getAuditLogDetail;
    private final ExportAuditLogsUseCase exportAuditLogs;
    private final EnvironmentResolver environmentResolver;
    private final AuditLogRestMapper mapper;
    public AuditLogController(ListAuditLogsUseCase listAuditLogs, GetAuditLogDetailUseCase getAuditLogDetail, ExportAuditLogsUseCase exportAuditLogs, EnvironmentResolver environmentResolver, AuditLogRestMapper mapper) {
        this.listAuditLogs = listAuditLogs; this.getAuditLogDetail = getAuditLogDetail; this.exportAuditLogs = exportAuditLogs; this.environmentResolver = environmentResolver; this.mapper = mapper;
    }
    @Operation(summary = "Query audit logs")
    @GetMapping
    public ResponseEntity<?> list(@RequestHeader("X-Environment") String environment,
                                  @RequestParam(defaultValue = "1") int page,
                                  @RequestParam(defaultValue = "20") int pageSize,
                                  @RequestParam(required = false) UUID actorUserId,
                                  @RequestParam(required = false) String action,
                                  @RequestParam(required = false) String resourceType,
                                  @RequestParam(required = false) Instant createdAfter,
                                  @RequestParam(required = false) Instant createdBefore) {
        UUID environmentId = environmentResolver.resolve(environment);
        return ResponseEntity.ok(mapper.toResponse(listAuditLogs.execute(mapper.toQuery(environmentId, new ListAuditLogsRequest(page, pageSize, actorUserId, action, resourceType, createdAfter, createdBefore)))));
    }
    @Operation(summary = "Get audit log detail")
    @GetMapping("/{id}")
    public ResponseEntity<?> detail(@RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
        UUID environmentId = environmentResolver.resolve(environment);
        return ResponseEntity.ok(mapper.toResponse(getAuditLogDetail.execute(new GetAuditLogDetailQuery(environmentId, id))));
    }
    @Operation(summary = "Export audit logs as CSV")
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestHeader("X-Environment") String environment,
                                         @RequestParam(required = false) UUID actorUserId,
                                         @RequestParam(required = false) String action,
                                         @RequestParam(required = false) String resourceType,
                                         @RequestParam(required = false) Instant createdAfter,
                                         @RequestParam(required = false) Instant createdBefore) {
        UUID environmentId = environmentResolver.resolve(environment);
        var view = exportAuditLogs.execute(mapper.toQuery(environmentId, new ExportAuditLogsRequest(actorUserId, action, resourceType, createdAfter, createdBefore)));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(view.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(view.filename()).build().toString())
                .body(view.content());
    }
}
