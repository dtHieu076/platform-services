export interface WebhookTestResultResponse {
  readonly httpStatus: number;
  readonly responseTimeMs: number;
  readonly signatureValid: boolean;
  readonly triggered: boolean;
  readonly message: string | null;
  readonly occurredAt: string;
}
