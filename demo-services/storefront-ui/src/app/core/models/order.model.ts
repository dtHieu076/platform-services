export interface CustomerInfo {
  readonly name: string;
  readonly email: string;
  readonly phone?: string;
}

export interface OrderItem {
  readonly sku: string;
  readonly qty: number;
}

export interface PlaceOrderRequest {
  readonly orderId: string;
  readonly customer: CustomerInfo;
  readonly shippingAddress: string;
  readonly items: readonly OrderItem[];
  readonly amount: number;
}

/** Response từ fraud-service — `ProcessInstanceResponse` của SDK, permissive. */
export interface PlaceOrderResponse {
  readonly id: string;
  readonly zeebeProcessInstanceKey?: number;
  readonly status?: string;
  readonly processKey?: string;
  readonly businessKey?: string | null;
  readonly [key: string]: unknown;
}

export type OrderRealtimeStatus = 'PAYMENT_READY' | 'COMPLETED' | 'FAILED';

export interface OrderRealtimeEvent {
  readonly orderId: string;
  readonly status: OrderRealtimeStatus;
  readonly paymentUrl?: string;
  readonly qrCode?: string;
  readonly checkoutUrl?: string;
  readonly amount?: number;
  readonly trackingNumber?: string;
  readonly message?: string;
  readonly occurredAt?: string;
}