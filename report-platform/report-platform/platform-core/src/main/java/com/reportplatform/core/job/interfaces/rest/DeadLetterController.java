package com.reportplatform.core.job.interfaces.rest;

import com.reportplatform.core.job.application.command.DiscardDeadLetterCommand;
import com.reportplatform.core.job.application.command.RequeueDeadLetterCommand;
import com.reportplatform.core.job.application.port.in.ManageDeadLetterUseCase;
import com.reportplatform.core.job.application.query.ListDeadLettersQuery;
import com.reportplatform.core.job.application.view.DeadLetterView;
import com.reportplatform.core.job.application.view.PageView;
import com.reportplatform.core.job.interfaces.rest.dto.response.DeadLetterResponse;
import com.reportplatform.core.job.interfaces.rest.mapper.JobRestMapper;
import com.reportplatform.core.shared.interfaces.rest.ApiResponse;
import com.reportplatform.core.shared.interfaces.rest.PageResponse;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/dead-letters")
class DeadLetterController {

    private final ManageDeadLetterUseCase manageDeadLetterUseCase;

    DeadLetterController(ManageDeadLetterUseCase manageDeadLetterUseCase) {
        this.manageDeadLetterUseCase = manageDeadLetterUseCase;
    }

    @GetMapping
    ResponseEntity<ApiResponse<PageResponse<DeadLetterResponse>>> list(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) Boolean resolved,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageView<DeadLetterView> paged = manageDeadLetterUseCase.list(
                new ListDeadLettersQuery(tenantId, resolved, page, pageSize));
        List<DeadLetterResponse> items = paged.items().stream()
                .map(JobRestMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.ok(
                PageResponse.of(items, paged.page(), paged.pageSize(), paged.totalItems())));
    }

    @PostMapping("/{id}/requeue")
    ResponseEntity<ApiResponse<DeadLetterResponse>> requeue(@PathVariable UUID id) {
        DeadLetterView v = manageDeadLetterUseCase.requeue(new RequeueDeadLetterCommand(id));
        return ResponseEntity.ok(ApiResponse.ok(JobRestMapper.toResponse(v)));
    }

    @DeleteMapping("/{id}")
    ResponseEntity<ApiResponse<Void>> discard(@PathVariable UUID id) {
        manageDeadLetterUseCase.discard(new DiscardDeadLetterCommand(id));
        return ResponseEntity.ok(ApiResponse.ok());
    }
}
