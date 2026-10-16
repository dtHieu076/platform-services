package com.workflowplatform.core.platform.workflowengine.zeebe.export;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.admin.PipelineAdminController;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.admin.PipelineStatsService;
import com.workflowplatform.core.shared.web.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/zeebe-export")
@RequiredArgsConstructor
public class ZeebeExportQueueController {

  private final PipelineAdminController pipelineAdmin;

  @GetMapping("/queue")
  public ResponseEntity<ApiResponse<PipelineStatsService.PipelineStats>> stats() {
    return pipelineAdmin.stats();
  }
}
