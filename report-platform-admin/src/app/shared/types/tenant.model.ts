export type TenantStatus = 'ACTIVE' | 'SUSPENDED' | 'DEACTIVATED';

export interface Tenant {
  id: string;
  tenantCode: string;
  name: string;
  description?: string;
  status: TenantStatus;
  createdAt: string;
  updatedAt: string;
}
