package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.port.in.ListServiceTopicPermissionsUseCase;
import com.workflowplatform.core.integration.application.port.out.ServiceTopicPermissionRepositoryPort;
import com.workflowplatform.core.integration.application.query.ListServiceTopicPermissionsQuery;
import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
import java.util.List;

public final class ListServiceTopicPermissionsHandler implements ListServiceTopicPermissionsUseCase {
    private final ServiceTopicPermissionRepositoryPort permissions;

    public ListServiceTopicPermissionsHandler(ServiceTopicPermissionRepositoryPort permissions) {
        this.permissions = permissions;
    }

    @Override
    public List<ServiceTopicPermissionView> execute(ListServiceTopicPermissionsQuery query) {
        return permissions.list(query.serviceId());
    }
}
