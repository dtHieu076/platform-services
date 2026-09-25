export type ServiceLookupStatus =
  | 'active'
  | 'inactive'
  | 'suspended'
  | 'deleted';

export interface ServiceLookupResponse {
  id: string;
  name: string;
  displayName: string;
  status: ServiceLookupStatus;
  connectionStatus: string;
}