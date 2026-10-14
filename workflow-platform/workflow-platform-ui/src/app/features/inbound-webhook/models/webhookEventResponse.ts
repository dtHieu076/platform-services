export type WebhookEventStatus =
  | 'received'
  | 'processed'
  | 'duplicated'
  | 'rejected_signature'
  | 'rejected_ip'
  | 'rejected_rate_limit'
  | 'rejected_disabled'
  | 'processing_failed';

export interface WebhookEventResponse {
  readonly id: string;
  readonly endpointId: string;
  readonly receivedAt: string;
  readonly httpMethod: string;
  readonly sourceIp: string | null;
  readonly status: WebhookEventStatus;
  readonly httpResponseCode: number | null;
  readonly triggeredInstanceId: string | null;
  readonly processingDurationMs: number | null;
  readonly dedupKey: string | null;
}
