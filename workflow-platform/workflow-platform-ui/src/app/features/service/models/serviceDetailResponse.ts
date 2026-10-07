import { ServiceCredentialListItemResponse } from '../public-api';
import { CredentialResponse } from './credentialResponse';
import { HealthCheckResponse } from './healthCheckResponse';
import { ServiceResponse } from './serviceResponse';

export interface ServiceTaskReferenceResponse {
  elementId: string;
  elementName: string | null;
}

export interface ServiceTopicParticipationResponse {
  permissionId: string;
  topicId: string;
  topicName: string;
  serviceTasks: ServiceTaskReferenceResponse[];
  grantedAt: string;
  grantedBy: string | null;
  onlineWorkerCount: number | null;
}

export interface ServiceProcessParticipationResponse {
  processDefinitionId: string;
  processKey: string;
  processName: string;
  processStatus: string;
  ownerTeamId: string | null;
  ownerTeamName: string | null;
  latestVersion: number;
  topics: ServiceTopicParticipationResponse[];
}

export interface OrphanServiceTopicPermissionResponse {
  permissionId: string;
  topicId: string;
  topicName: string;
  grantedAt: string;
  grantedBy: string | null;
  onlineWorkerCount: number | null;
}

export interface ServiceTopicPermissionResponse {
  id: string;
  serviceId: string;
  topicId: string;
  topicName: string;
  grantedAt: string;
  grantedBy: string | null;
  revokedAt: string | null;
  revokedBy: string | null;
}

export interface GrantServiceTopicPermissionRequest {
  topicId: string;
}

export interface ServiceDetailResponse {
  service: ServiceResponse;
  credentials: ServiceCredentialListItemResponse[];
  processParticipations: ServiceProcessParticipationResponse[];
  orphanTopicPermissions: OrphanServiceTopicPermissionResponse[];
  recentHealthChecks: HealthCheckResponse[];
}
