import { WebhookActionType, WebhookProvider } from './webhookEndpointResponse';

export interface CreateWebhookEndpointRequest {
  readonly name: string;
  readonly description?: string;
  readonly provider: WebhookProvider;
  readonly checksumKey: string;
  readonly actionType: WebhookActionType;
  readonly targetProcessKey?: string;
  readonly targetMessageName?: string;
  readonly targetSignalName?: string;
  readonly payloadMapping?: Record<string, string>;
  readonly ipAllowlist?: string[];
  readonly rateLimitPerMin?: number;
  readonly ownerTeamId: string;
}
