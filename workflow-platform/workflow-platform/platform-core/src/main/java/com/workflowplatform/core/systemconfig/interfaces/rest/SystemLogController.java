package com.workflowplatform.core.systemconfig.interfaces.rest;

import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import com.workflowplatform.core.systemconfig.application.port.in.QuerySystemLogsUseCase;
import com.workflowplatform.core.systemconfig.application.query.SystemLogQuery;
import com.workflowplatform.core.systemconfig.application.view.SystemLogPage;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system-logs")
@RequiredArgsConstructor
public class SystemLogController {

  private final QuerySystemLogsUseCase query;

  @GetMapping
  public ResponseEntity<ApiResponse<SystemLogPage>> query(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize,
      @RequestParam(required = false) String level,
      @RequestParam(required = false) String source,
      @RequestParam(required = false) Instant from,
      @RequestParam(required = false) Instant to) {
    SystemLogPage result =
        query.execute(
            new SystemLogQuery(environment, page, pageSize, level, source, null, from, to));
    return ResponseEntity.ok(ApiResponse.success(result));
  }
}
