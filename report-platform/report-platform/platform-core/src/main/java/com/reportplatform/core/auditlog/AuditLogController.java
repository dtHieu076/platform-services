package com.reportplatform.core.auditlog;

import com.reportplatform.core.auditlog.dto.AuditLogResponse;
import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.common.response.PageResponse;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    @Operation(summary = "Truy vấn nhật ký kiểm tra với bộ lọc")
    public ResponseEntity<ApiResponse<PageResponse<AuditLogResponse>>> queryAuditLog(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) AuditLogEntity.ActorType actorType,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageResponse<AuditLogResponse> response = auditLogService.queryAuditLog(tenantId, action, actorType, from, to,
                page, pageSize);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
