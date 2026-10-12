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

  /**
   * @deprecated Data đã chuyển sang
   * `GET /api/v1/services/{id}/permissions/topics/grouped`
   * (xem `GroupedTopicPermissionsResponse`).
   * Field này sẽ bị backend trả về mảng rỗng và sẽ bị gỡ sau khi FE migration xong.
   */
  processParticipations: ServiceProcessParticipationResponse[];

  /**
   * @deprecated Data đã chuyển sang
   * `GET /api/v1/services/{id}/permissions/topics/grouped`
   * (xem `GroupedTopicPermissionsResponse.orphans`).
   */
  orphanTopicPermissions: OrphanServiceTopicPermissionResponse[];

  recentHealthChecks: HealthCheckResponse[];
  /** Số job đang lock bởi service này (realtime qua detail API). */
  inFlightJobCount: number;

  /** Số job đã failed trong 24h qua. */
  failedJobCount24h: number;
}
