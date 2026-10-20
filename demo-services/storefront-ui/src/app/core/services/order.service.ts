import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { API_CONFIG } from '../config/api.config';
import { PlaceOrderRequest, PlaceOrderResponse } from '../models';

@Injectable({ providedIn: 'root' })
export class OrderService {
  private readonly http = inject(HttpClient);

  /**
   * Gọi POST /api/orders → fraud-service (qua proxy).
   * Body map vào StartOrderRequest của fraud-service.
   */
  placeOrder(req: PlaceOrderRequest): Observable<PlaceOrderResponse> {
    const body = {
      orderId: req.orderId,
      customerId: req.customer.email,
      customerEmail: req.customer.email,
      amount: req.amount,
      shippingAddress: req.shippingAddress,
      items: req.items,
      businessKey: req.orderId,
    };
    return this.http.post<PlaceOrderResponse>(
      `${API_CONFIG.fraudServiceBaseUrl}/orders/v2`,
      body,
    );
  }
}