package com.workflowplatform.core.systemconfig.interfaces.rest;

import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import com.workflowplatform.core.systemconfig.application.port.in.CreateEnvironmentUseCase;
import com.workflowplatform.core.systemconfig.application.port.in.ListEnvironmentsUseCase;
import com.workflowplatform.core.systemconfig.application.view.EnvironmentView;
import com.workflowplatform.core.systemconfig.interfaces.rest.mapper.EnvironmentRestMapper;
import com.workflowplatform.core.systemconfig.interfaces.rest.request.CreateEnvironmentRequest;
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

  private final CreateEnvironmentUseCase create;
  private final ListEnvironmentsUseCase list;
  private final EnvironmentRestMapper mapper;

  @PostMapping
  public ResponseEntity<ApiResponse<EnvironmentView>> create(
      @RequestBody CreateEnvironmentRequest request) {
    EnvironmentView view = create.execute(mapper.toCommand(request));
    return ResponseEntity.ok(ApiResponse.success(view));
  }

  @GetMapping
  public ResponseEntity<ApiResponse<List<EnvironmentView>>> list() {
    return ResponseEntity.ok(ApiResponse.success(list.execute()));
  }
}
