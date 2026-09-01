package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.port.in.ListServiceProcessPermissionsUseCase;
import com.workflowplatform.core.integration.application.port.out.ServiceProcessPermissionRepositoryPort;
import com.workflowplatform.core.integration.application.query.ListServiceProcessPermissionsQuery;
import com.workflowplatform.core.integration.application.view.ServiceProcessPermissionView;
import java.util.List;

public final class ListServiceProcessPermissionsHandler implements ListServiceProcessPermissionsUseCase {
    private final ServiceProcessPermissionRepositoryPort permissions;

    public ListServiceProcessPermissionsHandler(ServiceProcessPermissionRepositoryPort permissions) {
        this.permissions = permissions;
    }

    @Override
    public List<ServiceProcessPermissionView> execute(ListServiceProcessPermissionsQuery query) {
        return permissions.list(query.serviceId());
    }
}
