import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { API_CONFIG } from '../config/api.config';
import { OrderRealtimeEvent } from '../models';

@Injectable({ providedIn: 'root' })
export class OrderWebSocketService {
  connect(orderId: string): Observable<OrderRealtimeEvent> {
    return new Observable<OrderRealtimeEvent>((subscriber) => {
      const ws = new WebSocket(API_CONFIG.notificationWsUrl);

      const mapStatus = (event: string): OrderRealtimeEvent['status'] | null => {
        switch (event) {
          case 'payment-ready':   return 'PAYMENT_READY';
          case 'order-completed': return 'COMPLETED';
          case 'order-failed':    return 'FAILED';
          default:                return null;
        }
      };

      ws.onopen = () => {
        ws.send(JSON.stringify({ action: 'subscribe', orderId }));
      };

      ws.onmessage = (ev) => {
        try {
          const frame = JSON.parse(ev.data) as { event: string; data?: any };
          const status = mapStatus(frame.event);
          if (!status) return;
          subscriber.next({
            orderId: frame.data?.orderId ?? orderId,
            status,
            paymentUrl: frame.data?.paymentUrl,
            qrCode: frame.data?.qrCode,
            checkoutUrl: frame.data?.checkoutUrl,
            amount: frame.data?.amount,
            trackingNumber: frame.data?.trackingNumber,
            message: frame.data?.message,
            occurredAt: frame.data?.occurredAt,
          });
        } catch {
          /* frame malformed → bỏ qua */
        }
      };

      ws.onerror = () => console.warn('[WS] error for order', orderId);
      ws.onclose = () => console.info('[WS] closed for order', orderId);

      return () => {
        try { ws.close(); } catch { /* noop */ }
      };
    });
  }
}