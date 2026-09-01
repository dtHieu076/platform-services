package com.workflowplatform.core.systemconfig.application.port.in;

import com.workflowplatform.core.systemconfig.application.view.EnvironmentView;
import java.util.List;

public interface ListEnvironmentsUseCase {
    List<EnvironmentView> execute();
}
