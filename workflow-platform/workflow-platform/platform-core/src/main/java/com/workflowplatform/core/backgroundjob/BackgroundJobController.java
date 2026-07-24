package com.workflowplatform.core.backgroundjob;

import com.workflowplatform.core.backgroundjob.dto.BackgroundJobResponse;
import com.workflowplatform.core.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/background-jobs")
@RequiredArgsConstructor
@Tag(name = "Background Job", description = "APIs for polling and controlling asynchronous background jobs")
public class BackgroundJobController {

    private final BackgroundJobService backgroundJobService;

    @Operation(summary = "Get background job status", description = "Poll the status/result of an async job")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BackgroundJobResponse>> getById(@PathVariable("id") UUID id) {
        BackgroundJobResponse response = backgroundJobService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Cancel a background job", description = "US-E1-011 Scenario 2: Hủy bỏ một tác vụ nền đang xếp hàng (queued)")
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ROLE_PLATFORM_ADMIN', 'ROLE_PROCESS_OWNER')")
    public ResponseEntity<ApiResponse<Void>> cancel(@PathVariable("id") UUID id) {
        backgroundJobService.cancel(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @Operation(summary = "Tải file log xử lý chi tiết của Bulk Job", description = "API 7: Stream file CSV danh sách kết quả thực thi chi tiết của từng thực thể")
    @GetMapping("/{id}/log.csv")
    public ResponseEntity<StreamingResponseBody> downloadJobLog(@PathVariable("id") UUID id) {
        StreamingResponseBody responseBody = backgroundJobService.getJobLogCsvStream(id);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"bulk-job-log-" + id + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(responseBody);
    }
}