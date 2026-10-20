import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { API_CONFIG } from '../config/api.config';
import { OrderRealtimeEvent } from '../models';

/**
 * SSE client đến notification-service.
 *
 * Server phải phát các event (đặt tên qua `SseEmitter.event().name(...)`):
 *   - `payment-ready`   → { orderId, paymentUrl }
 *   - `order-completed` → { orderId, trackingNumber, status }
 *   - `order-failed`    → { orderId, status, message? }
 */
@Injectable({ providedIn: 'root' })
export class PaymentRealtimeService {
  connect(orderId: string): Observable<OrderRealtimeEvent> {
    return new Observable<OrderRealtimeEvent>((subscriber) => {
      const url =
        `${API_CONFIG.notificationServiceBaseUrl}/sse/orders/${encodeURIComponent(orderId)}`;
      const es = new EventSource(url);

      const wrap = (status: OrderRealtimeEvent['status']) =>
        (ev: MessageEvent) => {
          try {
            const payload = JSON.parse(ev.data) as Partial<OrderRealtimeEvent>;
            subscriber.next({
              orderId: payload.orderId ?? orderId,
              status,
              paymentUrl: payload.paymentUrl,
              trackingNumber: payload.trackingNumber,
              message: payload.message,
              occurredAt: payload.occurredAt,
            });
          } catch {
            // Bỏ qua frame malformed
          }
        };

      const onPaymentReady = wrap('PAYMENT_READY');
      const onCompleted = wrap('COMPLETED');
      const onFailed = wrap('FAILED');

      es.addEventListener('payment-ready', onPaymentReady);
      es.addEventListener('order-completed', onCompleted);
      es.addEventListener('order-failed', onFailed);

      es.onerror = () => {
        // EventSource tự retry; chỉ log
        console.warn('[SSE] error for order', orderId);
      };

      return () => {
        es.removeEventListener('payment-ready', onPaymentReady);
        es.removeEventListener('order-completed', onCompleted);
        es.removeEventListener('order-failed', onFailed);
        es.close();
      };
    });
  }
}