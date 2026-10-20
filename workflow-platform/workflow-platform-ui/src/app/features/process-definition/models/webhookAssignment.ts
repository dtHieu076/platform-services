export interface WebhookAssignment {
  readonly elementId: string;
  readonly messageName: string;
  readonly webhookEndpointId: string;
}

/** Option rút gọn trả về cho UI chọn webhook. */
export interface AssignableWebhookOption {
  readonly id: string;
  readonly name: string;
  readonly provider: string;
  readonly targetMessageName: string | null;
  readonly publicUrl: string;
  readonly actionType: string;
  readonly enabled: boolean;
}
