package com.workflowplatform.core.integration.interfaces.rest.mapper;
import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
import com.workflowplatform.core.integration.interfaces.rest.response.ServiceTopicPermissionResponse;
public final class ServicePermissionRestMapper { public ServiceTopicPermissionResponse toResponse(ServiceTopicPermissionView v){return new ServiceTopicPermissionResponse(v.id(),v.serviceId(),v.topicId(),v.topicName(),v.grantedAt(),v.grantedBy(),v.revokedAt(),v.revokedBy());} }
