package com.workflowplatform.core.integration.mapper;

import com.workflowplatform.core.integration.dto.PermissionContracts.ServiceProcessPermissionResponse;
import com.workflowplatform.core.integration.dto.PermissionContracts.ServiceTopicPermissionResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceCredentialResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceHealthCheckResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceListItemResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceLookupResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceResponse;
import com.workflowplatform.core.integration.entity.ServiceCredentialEntity;
import com.workflowplatform.core.integration.entity.ServiceEntity;
import com.workflowplatform.core.integration.entity.ServiceHealthCheckEntity;
import com.workflowplatform.core.integration.entity.ServiceProcessPermissionEntity;
import com.workflowplatform.core.integration.entity.ServiceTopicPermissionEntity;

public final class ServiceMapper {

    private ServiceMapper() {
    }

    // ============================================================
    // SERVICE
    // ============================================================

    public static ServiceResponse toResponse(ServiceEntity entity) {
        if (entity == null) {
            return null;
        }

        ServiceResponse.TransportConfiguration transport = "kafka".equalsIgnoreCase(entity.getCommunicationMode())
                ? new ServiceResponse.TransportConfiguration(
                        entity.getKafkaCommandTopic(), entity.getKafkaResultTopic())
                : null;

        ServiceResponse.LoadLimits loadLimits = new ServiceResponse.LoadLimits(
                entity.getMaxConcurrentTasks(), entity.getMaxTasksPerSecond());

        return new ServiceResponse(
                entity.getId(),
                entity.getName(),
                entity.getDisplayName(),
                entity.getDescription(),
                entity.getOwnerTeamId(),
                entity.getCommunicationMode(),
                transport,
                loadLimits,
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    public static ServiceListItemResponse toListItem(
            ServiceEntity entity, String ownerTeamName, String connectionStatus, Long activeWorkerCount) {

        if (entity == null) {
            return null;
        }
        return new ServiceListItemResponse(
                entity.getId(),
                entity.getName(),
                entity.getDisplayName(),
                entity.getOwnerTeamId(),
                ownerTeamName,
                entity.getCommunicationMode(),
                entity.getStatus(),
                entity.getLastHeartbeatAt(),
                connectionStatus,
                activeWorkerCount);
    }

    public static ServiceLookupResponse toLookup(ServiceEntity entity, String connectionStatus) {
        if (entity == null) {
            return null;
        }
        return new ServiceLookupResponse(
                entity.getId(),
                entity.getName(),
                entity.getDisplayName(),
                entity.getStatus(),
                connectionStatus);
    }

    // ============================================================
    // CREDENTIAL
    // ============================================================

    public static ServiceCredentialResponse toCredentialResponse(
            ServiceCredentialEntity entity, long useCount24h) {
        if (entity == null) {
            return null;
        }
        return new ServiceCredentialResponse(
                entity.getId(),
                entity.getServiceId(),
                entity.getLabel(),
                entity.getApiKeyPrefix(),
                entity.getIssuedAt(),
                entity.getExpiresAt(),
                entity.getRevokedAt(),
                entity.getIssuedBy(),
                entity.getLastUsedAt(),
                useCount24h);
    }

    // ============================================================
    // HEALTH CHECK
    // ============================================================

    public static ServiceHealthCheckResponse toHealthCheckResponse(ServiceHealthCheckEntity entity) {
        if (entity == null) {
            return null;
        }
        return new ServiceHealthCheckResponse(
                entity.getId(),
                entity.getServiceId(),
                entity.getStatus(),
                entity.getMessage(),
                entity.getLatencyMs(),
                entity.getMetadata(),
                entity.getCheckedAt());
    }

    // ============================================================
    // PERMISSIONS
    // ============================================================

    public static ServiceProcessPermissionResponse toProcessPermissionResponse(
            ServiceProcessPermissionEntity entity,
            String processDefinitionName,
            String processDefinitionKey,
            Integer processDefinitionVersion,
            String processDefinitionStatus,
            String grantedByName) {

        if (entity == null)
            return null;

        return new ServiceProcessPermissionResponse(
                entity.getId(),
                entity.getServiceId(),
                entity.getProcessDefinitionId(),
                processDefinitionName,
                processDefinitionKey,
                processDefinitionVersion,
                processDefinitionStatus,
                entity.getGrantedAt(),
                entity.getGrantedBy(),
                grantedByName);
    }

    public static ServiceTopicPermissionResponse toTopicPermissionResponse(
            ServiceTopicPermissionEntity entity) {
        if (entity == null) {
            return null;
        }
        return new ServiceTopicPermissionResponse(
                entity.getId(),
                entity.getServiceId(),
                entity.getTopicId(),
                entity.getTopicName(),
                entity.getGrantedAt(),
                entity.getGrantedBy(),
                entity.getRevokedAt(),
                entity.getRevokedBy());
    }
}