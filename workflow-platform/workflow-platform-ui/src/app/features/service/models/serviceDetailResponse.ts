import { CredentialResponse } from './credentialResponse';
import { HealthCheckResponse } from './healthCheckResponse';
import { ServiceResponse } from './serviceResponse';

export interface ServiceProcessPermissionResponse {
    id: string;
    serviceId: string;
    processDefinitionId: string;
    grantedAt: string;
    grantedBy: string | null;
}

export interface ServiceTopicPermissionResponse {
    id: string;
    serviceId: string;
    topicName: string;
    grantedAt: string;
    grantedBy: string | null;
}

export interface ServiceDetailResponse {
    service: ServiceResponse;
    credentials: CredentialResponse[];
    processPermissions: ServiceProcessPermissionResponse[];
    topicPermissions: ServiceTopicPermissionResponse[];
    recentHealthChecks: HealthCheckResponse[];
}