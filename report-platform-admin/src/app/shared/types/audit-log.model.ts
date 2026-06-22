export type AuditActorType = 'ADMIN' | 'CONSUMER' | 'PROVIDER' | 'SYSTEM';
export type AuditResult = 'SUCCESS' | 'FAIL';

export interface AuditLog {
  id: string;
  tenantId?: string;
  tenantCode?: string;
  actorType: AuditActorType;
  actorId?: string;
  action: string;
  targetEntityType?: string;
  targetEntityId?: string;
  detail?: Record<string, unknown>;
  result: AuditResult;
  createdAt: string;
}
