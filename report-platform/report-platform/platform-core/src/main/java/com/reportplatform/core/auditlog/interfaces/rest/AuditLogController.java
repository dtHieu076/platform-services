package com.reportplatform.core.auditlog.interfaces.rest;

import com.reportplatform.core.auditlog.application.port.in.GetAuditLogUseCase;
import com.reportplatform.core.auditlog.application.port.in.SearchAuditLogsUseCase;
import com.reportplatform.core.auditlog.application.query.GetAuditLogQuery;
import com.reportplatform.core.auditlog.application.query.SearchAuditLogsQuery;
import com.reportplatform.core.auditlog.application.view.AuditLogView;
import com.reportplatform.core.auditlog.application.view.PageView;
import com.reportplatform.core.auditlog.domain.model.ActorType;
import com.reportplatform.core.auditlog.domain.model.AuditResult;
import com.reportplatform.core.auditlog.interfaces.rest.dto.response.AuditLogResponse;
import com.reportplatform.core.auditlog.interfaces.rest.mapper.AuditLogRestMapper;
import com.reportplatform.core.shared.interfaces.rest.ApiResponse;
import com.reportplatform.core.shared.interfaces.rest.PageResponse;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * §6 R6 — PACKAGE-PRIVATE.
 * Chỉ hỗ trợ đọc — audit ghi qua RecordAuditUseCase gọi nội bộ từ feature khác.
 */
@RestController
@RequestMapping("/api/v1/admin/audit-logs")
class AuditLogController {

    private final GetAuditLogUseCase getAuditLogUseCase;
    private final SearchAuditLogsUseCase searchAuditLogsUseCase;

    AuditLogController(GetAuditLogUseCase getAuditLogUseCase,
                       SearchAuditLogsUseCase searchAuditLogsUseCase) {
        this.getAuditLogUseCase = getAuditLogUseCase;
        this.searchAuditLogsUseCase = searchAuditLogsUseCase;
    }

    @GetMapping("/{id}")
    ResponseEntity<ApiResponse<AuditLogResponse>> get(@PathVariable UUID id) {
        AuditLogView v = getAuditLogUseCase.execute(new GetAuditLogQuery(id));
        return ResponseEntity.ok(ApiResponse.ok(AuditLogRestMapper.toResponse(v)));
    }

    @GetMapping
    ResponseEntity<ApiResponse<PageResponse<AuditLogResponse>>> search(
            @RequestParam(required = false) ActorType actorType,
            @RequestParam(required = false) UUID actorId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) AuditResult result,
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) UUID targetId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fromTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant toTime,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int pageSize) {

        SearchAuditLogsQuery q = new SearchAuditLogsQuery(
                actorType, actorId, action, result, targetType, targetId,
                fromTime, toTime, page, pageSize);
        PageView<AuditLogView> paged = searchAuditLogsUseCase.execute(q);
        List<AuditLogResponse> items = paged.items().stream()
                .map(AuditLogRestMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.ok(
                PageResponse.of(items, paged.page(), paged.pageSize(), paged.totalItems())));
    }
}
