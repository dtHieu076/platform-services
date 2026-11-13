package com.workflowplatform.core.systemconfig;

import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.SystemLogPageResponse;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.SystemLogRequest;
import com.workflowplatform.core.systemconfig.service.SystemLogService;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system-logs")
@RequiredArgsConstructor
public class SystemLogController {

  private final SystemLogService logService;

  @GetMapping
  public ResponseEntity<ApiResponse<SystemLogPageResponse>> query(
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize,
      @RequestParam(required = false) String level,
      @RequestParam(required = false) String source,
      @RequestParam(required = false) Instant from,
      @RequestParam(required = false) Instant to) {

    SystemLogRequest request = new SystemLogRequest(page, pageSize, level, source, null, from, to);

    return ResponseEntity.ok(ApiResponse.success(logService.query(request)));
  }
}
