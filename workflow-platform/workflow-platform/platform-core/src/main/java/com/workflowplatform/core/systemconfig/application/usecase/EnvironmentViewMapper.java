package com.workflowplatform.core.systemconfig.application.usecase;

import com.workflowplatform.core.systemconfig.application.view.EnvironmentView;
import com.workflowplatform.core.systemconfig.domain.model.Environment;

final class EnvironmentViewMapper {

    private EnvironmentViewMapper() {
    }

    static EnvironmentView from(Environment e) {
        return new EnvironmentView(e.id(), e.name(), e.displayName(), e.description(), e.production(), e.createdAt(), e.updatedAt());
    }
}
