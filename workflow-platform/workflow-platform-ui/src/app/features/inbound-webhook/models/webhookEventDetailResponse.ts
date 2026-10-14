import { WebhookEventStatus } from './webhookEventResponse';

export interface WebhookEventDetailResponse {
  readonly id: string;
  readonly endpointId: string;
  readonly receivedAt: string;
  readonly httpMethod: string;
  readonly sourceIp: string | null;
  readonly userAgent: string | null;
  readonly headers: Readonly<Record<string, unknown>>;
  readonly rawBody: string | null;
  readonly bodySizeBytes: number | null;
  readonly signatureValid: boolean | null;
  readonly signatureValue: string | null;
  readonly status: WebhookEventStatus;
  readonly httpResponseCode: number | null;
  readonly errorMessage: string | null;
  readonly mappedVariables: Readonly<Record<string, unknown>>;
  readonly triggeredInstanceId: string | null;
  readonly triggeredAt: string | null;
  readonly processingDurationMs: number | null;
  readonly dedupKey: string | null;
}
