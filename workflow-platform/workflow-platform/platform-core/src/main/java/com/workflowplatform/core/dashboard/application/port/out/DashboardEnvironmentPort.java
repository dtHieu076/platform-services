package com.workflowplatform.core.dashboard.application.port.out;

import java.util.UUID;

public interface DashboardEnvironmentPort {
    UUID resolve(String environment);
}
