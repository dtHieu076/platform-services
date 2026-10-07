package com.fraud_service_demo.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Payload demo để khởi động process order-fulfillment-v2. Các field map 1-1 với biến mà các Job
 * Worker đang đọc.
 */
public record StartOrderRequest(
    String orderId,
    String customerId,
    String customerEmail,
    BigDecimal amount,
    String shippingAddress,
    List<Map<String, Object>> items, // [{ "sku": "SKU-A", "qty": 2 }]
    String businessKey // optional
    ) {}
