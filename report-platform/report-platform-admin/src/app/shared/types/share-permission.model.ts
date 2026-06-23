export interface SharePermission {
  id: string;
  ownerTenantId: string;
  ownerTenantCode?: string;
  targetTenantId: string;
  targetTenantCode?: string;
  reportCode: string;
  expiresAt?: string;
  createdBy?: string;
  createdAt: string;
}
