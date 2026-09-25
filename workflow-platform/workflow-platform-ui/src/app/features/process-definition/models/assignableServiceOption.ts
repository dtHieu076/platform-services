export type AssignableServiceStatus =
  | 'active'
  | 'inactive';

export interface AssignableServiceOption {
  id: string;
  name: string;
  displayName: string;
  status: AssignableServiceStatus;
  connectionStatus: string;
}