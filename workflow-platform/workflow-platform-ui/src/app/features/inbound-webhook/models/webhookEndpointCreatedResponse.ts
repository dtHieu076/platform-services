import { WebhookEndpointResponse } from './webhookEndpointResponse';

/**
 * Response khi tạo endpoint hoặc rotate secret — chứa checksum key plaintext.
 * CHỈ hiển thị một lần duy nhất (show-once).
 */
export interface WebhookEndpointCreatedResponse {
  readonly endpoint: WebhookEndpointResponse;
  readonly publicUrl: string;
  readonly checksumKey: string;
  readonly warning: string;
}
