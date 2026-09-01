package com.workflowplatform.core.integration.application.mapper;

import com.workflowplatform.core.integration.application.view.ServiceProcessPermissionView;
import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
import com.workflowplatform.core.integration.domain.model.ServiceProcessPermission;
import com.workflowplatform.core.integration.domain.model.ServiceTopicPermission;

public final class ServicePermissionViewMapper {

    public ServiceProcessPermissionView toView(ServiceProcessPermission permission) {
        return new ServiceProcessPermissionView(
                permission.id(),
                permission.serviceId(),
                permission.processDefinitionId(),
                permission.grantedAt(),
                permission.grantedBy()
        );
    }

    public ServiceTopicPermissionView toView(ServiceTopicPermission permission) {
        return new ServiceTopicPermissionView(
                permission.id(),
                permission.serviceId(),
                permission.topicId(),
                permission.topicName().value(),
                permission.grantedAt(),
                permission.grantedBy(),
                permission.revokedAt()
        );
    }
}