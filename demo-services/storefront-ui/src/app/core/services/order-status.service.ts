import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, catchError, map, of } from 'rxjs';

import { API_CONFIG } from '../config/api.config';

export type OrderStatusValue = 'RUNNING' | 'COMPLETED' | 'TERMINATED' | 'INCIDENT' | 'UNKNOWN';

export interface OrderStatusResult {
  readonly orderId: string;
  readonly status: OrderStatusValue;
  readonly processInstanceId?: string;
}

/**
 * Fallback polling khi SSE không khả dụng hoặc khi user mở return page
 * sau khi đơn đã xong (SSE không phát lại event cũ).
 *
 * NOTE: Endpoint `GET /api/orders/{orderId}/status` cần fraud-service cung cấp.
 * Nếu chưa có → trả về UNKNOWN (storefront sẽ rely vào SSE).
 */
@Injectable({ providedIn: 'root' })
export class OrderStatusService {
  private readonly http = inject(HttpClient);

  fetchStatus(orderId: string): Observable<OrderStatusResult> {
    return this.http
      .get<unknown>(`${API_CONFIG.fraudServiceBaseUrl}/orders/${encodeURIComponent(orderId)}/status`)
      .pipe(
        map((res) => {
          const data = (res as { data?: unknown })?.data ?? res;
          const value = (data as { status?: string })?.status ?? 'UNKNOWN';
          return {
            orderId,
            status: (value.toUpperCase() as OrderStatusValue) ?? 'UNKNOWN',
            processInstanceId: (data as { processInstanceId?: string })?.processInstanceId,
          };
        }),
        catchError(() =>
          of<OrderStatusResult>({ orderId, status: 'UNKNOWN' }),
        ),
      );
  }
}