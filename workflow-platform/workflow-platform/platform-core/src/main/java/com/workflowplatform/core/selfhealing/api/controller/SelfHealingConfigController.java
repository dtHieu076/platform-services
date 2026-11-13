package com.workflowplatform.core.selfhealing.api.controller;

import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.SelfHealingConfigResponse;
import com.workflowplatform.core.selfhealing.core.config.SelfHealingProperties;
import com.workflowplatform.core.shared.web.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/selfhealing/config")
@RequiredArgsConstructor
public class SelfHealingConfigController {

  private final SelfHealingProperties properties;

  @GetMapping
  public ResponseEntity<ApiResponse<SelfHealingConfigResponse>> get() {
    var llm = properties.llm();
    var sug = properties.suggestion();
    var body =
        new SelfHealingConfigResponse(
            llm != null && Boolean.TRUE.equals(llm.enabled()),
            llm == null ? "noop" : llm.provider(),
            llm == null ? "noop" : llm.model(),
            llm == null || llm.maxCallsPerHour() == null ? 100 : llm.maxCallsPerHour(),
            sug == null || Boolean.TRUE.equals(sug.enabled()),
            true);
    return ResponseEntity.ok(ApiResponse.success(body));
  }
}
