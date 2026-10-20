import { WebhookActionType } from './webhookEndpointResponse';

export interface UpdateWebhookEndpointRequest {
  readonly name: string;
  readonly description?: string;
  readonly checksumKey?: string;
  readonly actionType: WebhookActionType;
  readonly targetProcessKey?: string;
  readonly targetMessageName?: string;
  readonly targetSignalName?: string;
  readonly payloadMapping?: Record<string, string>;
  readonly ipAllowlist?: string[];
  readonly rateLimitPerMin?: number;
  readonly ownerTeamId?: string;
}
