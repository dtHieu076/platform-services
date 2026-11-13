package com.workflowplatform.core.systemconfig;

import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.CreateEnvironmentRequest;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.EnvironmentResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/environments")
@RequiredArgsConstructor
public class EnvironmentController {

  private final EnvironmentService environmentService;

  @PostMapping
  public ResponseEntity<ApiResponse<EnvironmentResponse>> create(
      @Valid @RequestBody CreateEnvironmentRequest request) {
    return ResponseEntity.ok(ApiResponse.success(environmentService.create(request)));
  }

  @GetMapping
  public ResponseEntity<ApiResponse<List<EnvironmentResponse>>> list() {
    return ResponseEntity.ok(ApiResponse.success(environmentService.list()));
  }
}
