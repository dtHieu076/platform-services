package com.reportplatform.core.job.controller;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.common.response.PageResponse;
import com.reportplatform.core.job.dto.DeadLetterSummaryResponse;
import com.reportplatform.core.job.dto.DiscardDeadLetterRequest;
import com.reportplatform.core.job.dto.DiscardDeadLetterResponse;
import com.reportplatform.core.job.dto.RetryDeadLetterResponse;
import com.reportplatform.core.job.entity.DeadLetterRecordEntity;
import com.reportplatform.core.job.service.DeadLetterService;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/dead-letters")
@RequiredArgsConstructor
public class DeadLetterController {

    private final DeadLetterService deadLetterService;

    @GetMapping
    @Operation(summary = "Danh sách các bản ghi dead letter theo trạng thái")
    public ResponseEntity<ApiResponse<PageResponse<DeadLetterSummaryResponse>>> listDeadLetters(
            @RequestParam(required = false) DeadLetterRecordEntity.DeadLetterStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageResponse<DeadLetterSummaryResponse> response = deadLetterService.listDeadLetters(status, page, pageSize);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/{id}/retry")
    @Operation(summary = "Thử lại job dead letter")
    public ResponseEntity<ApiResponse<RetryDeadLetterResponse>> retryDeadLetter(
            @PathVariable UUID id) {
        RetryDeadLetterResponse response = deadLetterService.retryDeadLetter(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/{id}/discard")
    @Operation(summary = "Hủy bỏ job dead letter")
    public ResponseEntity<ApiResponse<DiscardDeadLetterResponse>> discardDeadLetter(
            @PathVariable UUID id,
            @Valid @RequestBody DiscardDeadLetterRequest request) {
        DiscardDeadLetterResponse response = deadLetterService.discardDeadLetter(id, request.getDiscardReason());
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
