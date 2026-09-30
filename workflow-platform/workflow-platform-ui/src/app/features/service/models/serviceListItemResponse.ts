export type ServiceLifecycleStatus =
  | 'inactive'
  | 'active'
  | 'suspended';

export type ServiceConnectionStatus =
  | 'online'
  | 'offline'
  | 'unknown';

export interface ServiceListItemResponse {
  id: string;
  serviceId: string;
  displayName: string;
  ownerTeamId: string | null;
  ownerTeamName: string | null;
  communicationMode: string;
  lifecycleStatus: ServiceLifecycleStatus;
  lastHeartbeatAt: string | null;
  connectionStatus: ServiceConnectionStatus;
  activeWorkerCount: number | null;
}