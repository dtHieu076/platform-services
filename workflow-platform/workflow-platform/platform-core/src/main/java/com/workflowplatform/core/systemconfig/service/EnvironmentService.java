package com.workflowplatform.core.systemconfig.service;

import com.workflowplatform.core.systemconfig.dto.request.CreateEnvironmentRequest;
import com.workflowplatform.core.systemconfig.dto.response.EnvironmentResponse;
import java.util.List;

public interface EnvironmentService {

  EnvironmentResponse create(CreateEnvironmentRequest request);

  List<EnvironmentResponse> list();
}
