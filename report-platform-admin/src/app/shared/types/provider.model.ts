export type ProviderStatus = 'ACTIVE' | 'REVOKED';

export interface ProviderRegistration {
  id: string;
  tenantId: string;
  tenantCode?: string;
  callbackUrl: string;
  apiKeyPrefix: string;
  apiKey?: string;
  maxAttempts?: number;
  initialBackoffMs?: number;
  backoffMultiplier?: number;
  timeoutMs?: number;
  pullRateLimitPerMin: number;
  maxPayloadBytes: number;
  status: ProviderStatus;
  createdAt: string;
  updatedAt: string;
}
