/**
 * Response của một webhook endpoint.
 *
 * Không chứa checksum key (plaintext) — chỉ chứa prefix để hiển thị masked.
 * Field `pathSecret` có trong response để FE render URL đầy đủ.
 */
export interface WebhookEndpointResponse {
  readonly id: string;
  readonly environmentId: string;
  readonly name: string;
  readonly description: string | null;
  readonly provider: WebhookProvider;
  readonly pathSecret: string;
  readonly publicUrl: string;
  readonly checksumKeyPrefix: string;
  readonly signatureHeader: string;
  readonly signatureAlgorithm: string;
  readonly actionType: WebhookActionType;
  readonly targetProcessKey: string | null;
  readonly targetMessageName: string | null;
  readonly targetSignalName: string | null;
  readonly payloadMapping: Readonly<Record<string, string>>;
  readonly ipAllowlist: readonly string[];
  readonly rateLimitPerMin: number;
  readonly enabled: boolean;
  readonly ownerTeamId: string | null;
  readonly createdBy: string | null;
  readonly createdAt: string;
  readonly updatedAt: string;
  readonly disabledAt: string | null;
}

export type WebhookProvider = 'payos' | 'stripe' | 'generic';

export type WebhookActionType =
  | 'start_process'
  | 'correlate_message'
  | 'broadcast_signal';

export interface WebhookPagedData<T> {
  readonly items: T[];
  readonly totalItems: number;
  readonly page: number;
  readonly pageSize: number;
}