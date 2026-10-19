package com.workflowplatform.core.job;

import com.workflowplatform.core.job.dto.request.ListJobsRequest;
import com.workflowplatform.core.job.dto.response.JobDetailResponse;
import com.workflowplatform.core.job.dto.response.JobListItemResponse;
import com.workflowplatform.core.job.dto.response.JobPageResponse;
import com.workflowplatform.core.job.service.JobQueryService;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.shared.web.PageResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/jobs")
public class JobController {

  private final JobQueryService queryService;
  private final EnvironmentResolver environmentResolver;
  private final ActorContextPort actorContext;

  // ============================================================
  // LIST
  // ============================================================

  @GetMapping
  public ResponseEntity<PageResponse<JobListItemResponse>> list(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize,
      @RequestParam(required = false) List<String> status,
      @RequestParam(required = false) UUID topicId,
      @RequestParam(required = false) String topicName,
      @RequestParam(required = false) UUID processDefinitionId,
      @RequestParam(required = false) UUID processInstanceId,
      @RequestParam(required = false) UUID lockedByServiceId,
      @RequestParam(required = false) Instant createdAfter,
      @RequestParam(required = false) Instant createdBefore,
      @RequestParam(defaultValue = "createdAt") String sortBy,
      @RequestParam(defaultValue = "desc") String sortDir) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    ListJobsRequest request =
        new ListJobsRequest(
            page,
            pageSize,
            status,
            topicId,
            topicName,
            processDefinitionId,
            processInstanceId,
            lockedByServiceId,
            createdAfter,
            createdBefore,
            sortBy,
            sortDir);

    JobPageResponse result = queryService.list(environmentId, request, actor);

    return ResponseEntity.ok(
        PageResponse.of(result.items(), result.page(), result.pageSize(), result.totalItems()));
  }

  // ============================================================
  // DETAIL — path param giờ là zeebeKey (Long)
  // ============================================================

  @GetMapping("/{zeebeKey}")
  public ResponseEntity<ApiResponse<JobDetailResponse>> detail(
      @RequestHeader("X-Environment") String environment, @PathVariable("zeebeKey") Long zeebeKey) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    return ResponseEntity.ok(
        ApiResponse.success(queryService.getByZeebeKey(environmentId, zeebeKey, actor)));
  }
}
