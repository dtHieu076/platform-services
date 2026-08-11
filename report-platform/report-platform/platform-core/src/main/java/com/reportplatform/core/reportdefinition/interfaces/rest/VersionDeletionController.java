package com.reportplatform.core.reportdefinition.interfaces.rest;

import com.reportplatform.core.shared.interfaces.rest.ApiResponse;
import com.reportplatform.core.reportdefinition.application.command.DeleteVersionCommand;
import com.reportplatform.core.reportdefinition.application.port.in.DeleteVersionUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * US-012 S8 — xóa cứng version. Controller RIÊNG (cùng path prefix) để KHÔNG đụng
 * ReportDefinitionAdminController (file lớn). Spring cho phép nhiều @RestController cùng
 * prefix nếu path+method khác nhau.
 *
 * DELETE /api/v1/admin/report-definitions/{id}/versions/{versionId}?force=&reason=
 *   - version chưa ARCHIVED -> 409 DEFINITION_VERSION_NOT_ARCHIVED (A1).
 *   - còn Consumer pin / không xác nhận được usage, !force -> 409 DEFINITION_VERSION_PINNED.
 *   - force=true thiếu reason -> 400 DEFINITION_FORCE_DELETE_REASON_REQUIRED.
 *   - version cuối cùng -> 409 DEFINITION_CANNOT_DELETE_LAST_VERSION.
 */
@RestController
@RequestMapping("/api/v1/admin/report-definitions")
class VersionDeletionController {

    private final DeleteVersionUseCase deleteVersionUseCase;

    VersionDeletionController(DeleteVersionUseCase deleteVersionUseCase) {
        this.deleteVersionUseCase = deleteVersionUseCase;
    }

    @DeleteMapping("/{id}/versions/{versionId}")
    ResponseEntity<ApiResponse<Void>> deleteVersion(
            @PathVariable UUID id, @PathVariable UUID versionId,
            @RequestParam(name = "force", defaultValue = "false") boolean force,
            @RequestParam(name = "reason", required = false) String reason) {
        deleteVersionUseCase.execute(new DeleteVersionCommand(id, versionId, force, reason));
        return ResponseEntity.ok(ApiResponse.ok());
    }
}
