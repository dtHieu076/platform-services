export interface ServiceProcessPermissionResponse {
  readonly id: string;
  readonly serviceId: string;
  readonly processDefinitionId: string;
  readonly processDefinitionName: string | null;
  readonly processDefinitionKey: string | null;
  readonly processDefinitionVersion: number | null;
  readonly processDefinitionStatus: string | null;
  readonly grantedAt: string;
  readonly grantedBy: string | null;
  readonly grantedByName: string | null;
}
