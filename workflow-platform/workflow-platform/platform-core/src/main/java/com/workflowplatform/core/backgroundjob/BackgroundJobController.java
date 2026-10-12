package com.workflowplatform.core.backgroundjob;

import com.workflowplatform.core.backgroundjob.dto.request.CreateBackgroundJobRequest;
import com.workflowplatform.core.backgroundjob.dto.request.ListBackgroundJobsRequest;
import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobDetailsResponse;
import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobPageResponse;
import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobReceiptResponse;
import com.workflowplatform.core.backgroundjob.service.BackgroundJobCommandService;
import com.workflowplatform.core.backgroundjob.service.BackgroundJobQueryService;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
@RequestMapping("/api/v1/background-jobs")
@RequiredArgsConstructor
public class BackgroundJobController {

  private static final UUID SYSTEM_ACTOR_ID = new UUID(0L, 0L);

  private final BackgroundJobCommandService commandService;
  private final BackgroundJobQueryService queryService;

  // ============================================================
  // CREATE
  // ============================================================

  @PostMapping
  public ResponseEntity<BackgroundJobReceiptResponse> create(
      @RequestBody CreateBackgroundJobRequest request) {

    return ResponseEntity.status(HttpStatus.CREATED)
        .body(commandService.create(request, SYSTEM_ACTOR_ID));
  }

  // ============================================================
  // GET / LIST
  // ============================================================

  @GetMapping("/{id}")
  public ResponseEntity<BackgroundJobDetailsResponse> get(@PathVariable UUID id) {
    return ResponseEntity.ok(queryService.getById(id));
  }

  @GetMapping
  public ResponseEntity<BackgroundJobPageResponse> list(
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String jobType,
      @RequestParam(required = false) String createdByEmail,
      @RequestParam(required = false) Instant createdAfter,
      @RequestParam(required = false) Instant createdBefore,
      @RequestParam(defaultValue = "createdAt") String sortBy,
      @RequestParam(defaultValue = "desc") String sortDir) {

    var request =
        new ListBackgroundJobsRequest(
            page,
            pageSize,
            status,
            jobType,
            createdByEmail,
            createdAfter,
            createdBefore,
            sortBy,
            sortDir);

    return ResponseEntity.ok(queryService.list(request));
  }

  // ============================================================
  // CANCEL
  // ============================================================

  @PostMapping("/{id}/cancel")
  public ResponseEntity<Void> cancel(@PathVariable UUID id) {
    commandService.cancel(id, null, null);
    return ResponseEntity.noContent().build();
  }

  // ============================================================
  // LOG CSV
  // ============================================================

  @GetMapping("/{id}/log.csv")
  public ResponseEntity<StreamingResponseBody> log(@PathVariable UUID id) {
    StreamingResponseBody body = outputStream -> queryService.writeLogCsv(id, outputStream);
    return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).body(body);
  }
}
