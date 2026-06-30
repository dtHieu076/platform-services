package com.workflow_platform.core.environment;

import com.workflow_platform.core.environment.dto.*;
import java.util.List;

public interface EnvironmentService {
    EnvironmentResponse create(CreateEnvironmentRequest dto);
    List<EnvironmentResponse> list();
}
