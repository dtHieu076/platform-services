package com.workflowplatform.core.systemconfig;

import com.workflowplatform.core.systemconfig.dto.CreateEnvironmentRequest;
import com.workflowplatform.core.systemconfig.dto.EnvironmentResponse;

import java.util.List;

/**
 * Service contract for Environment use cases (UC-44).
 */
public interface EnvironmentService {

    // UC-44: create a new environment (dev/staging/production)
    EnvironmentResponse create(CreateEnvironmentRequest request);

    // UC-44: list all environments
    List<EnvironmentResponse> list();
}
