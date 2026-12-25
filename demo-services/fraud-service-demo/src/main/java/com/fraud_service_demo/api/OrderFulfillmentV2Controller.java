
package com.fraud_service_demo.api;

import com.workflowplatform.sdk.client.WorkflowPlatformClient;
import com.workflowplatform.sdk.dto.process.ProcessInstanceResponse;
import com.workflowplatform.sdk.dto.process.StartProcessInstanceRequest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/orders/fulfillment-v2")
public class OrderFulfillmentV2Controller {

    private static final Logger LOG =
            LoggerFactory.getLogger(OrderFulfillmentV2Controller.class);

    private static final String PROCESS_KEY = "order-fulfillment-v2";
    private static final int MAX_BATCH_SIZE = 100;

    private final WorkflowPlatformClient client;

    public OrderFulfillmentV2Controller(WorkflowPlatformClient client) {
        this.client = client;
    }

    // ============================================================
    // START ONE ORDER
    // ============================================================

    @PostMapping
    public ResponseEntity<ProcessInstanceResponse> startOrder(
            @RequestBody StartOrderRequest req) {

        validateInput(req.customerId(), req.amount());

        String orderId = hasText(req.orderId())
                ? req.orderId().trim()
                : generateOrderId();

        String businessKey = hasText(req.businessKey())
                ? req.businessKey().trim()
                : orderId;

        ProcessInstanceResponse response = createInstance(
                orderId,
                businessKey,
                req.customerId(),
                req.customerEmail(),
                req.amount(),
                req.shippingAddress(),
                req.items()
        );

        return ResponseEntity.accepted().body(response);
    }

    // ============================================================
    // START BATCH ORDERS
    // ============================================================

    @PostMapping("/batch")
    public ResponseEntity<BatchStartOrderResponse> startBatch(
            @RequestBody BatchStartOrderRequest req) {

        if (req.count() == null
                || req.count() < 1
                || req.count() > MAX_BATCH_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "count must be between 1 and " + MAX_BATCH_SIZE
            );
        }

        validateInput(req.customerId(), req.amount());

        String orderPrefix = hasText(req.orderIdPrefix())
                ? req.orderIdPrefix().trim()
                : "ORD-LOAD";

        String businessPrefix = hasText(req.businessKeyPrefix())
                ? req.businessKeyPrefix().trim()
                : orderPrefix;

        List<BatchStartResult> results = new ArrayList<>();

        int started = 0;

        for (int i = 1; i <= req.count(); i++) {

            String suffix = String.format("%02d", i);

            String orderId = orderPrefix + "-" + suffix;
            String businessKey = businessPrefix + "-" + suffix;

            try {
                ProcessInstanceResponse response = createInstance(
                        orderId,
                        businessKey,
                        req.customerId(),
                        req.customerEmail(),
                        req.amount(),
                        req.shippingAddress(),
                        req.items()
                );

                started++;

                results.add(new BatchStartResult(
                        i,
                        orderId,
                        businessKey,
                        true,
                        response.getId(),
                        response.getZeebeProcessInstanceKey(),
                        response.getStatus(),
                        null
                ));

            } catch (RuntimeException ex) {

                LOG.error(
                        "Failed to start order {}: {}",
                        orderId,
                        ex.getMessage()
                );

                results.add(new BatchStartResult(
                        i,
                        orderId,
                        businessKey,
                        false,
                        null,
                        null,
                        null,
                        ex.getMessage()
                ));
            }
        }

        int failed = req.count() - started;

        BatchStartOrderResponse result = new BatchStartOrderResponse(
                PROCESS_KEY,
                req.count(),
                started,
                failed,
                results
        );

        return ResponseEntity.status(
                failed == 0
                        ? HttpStatus.ACCEPTED
                        : HttpStatus.MULTI_STATUS
        ).body(result);
    }

    // ============================================================
    // PROCESS INSTANCE CREATION
    // ============================================================

    private ProcessInstanceResponse createInstance(
            String orderId,
            String businessKey,
            String customerId,
            String customerEmail,
            BigDecimal amount,
            String shippingAddress,
            List<Map<String, Object>> items) {

        Map<String, Object> variables = new HashMap<>();

        variables.put("orderId", orderId);
        variables.put("customerId", customerId);
        variables.put("customerEmail", customerEmail);
        variables.put("amount", amount);
        variables.put("shippingAddress", shippingAddress);
        variables.put("items", items == null ? List.of() : items);

        StartProcessInstanceRequest request =
                StartProcessInstanceRequest.builder()
                        .processKey(PROCESS_KEY)
                        .businessKey(businessKey)
                        .variables(variables)
                        .callerReference("fraud-service-demo-order-fulfillment-v2")
                        .build();

        ProcessInstanceResponse response =
                client.processInstance().start(request);

        LOG.info(
                "[ORDER-FULFILLMENT-V2] Started order={} businessKey={} instanceId={} zeebeKey={}",
                orderId,
                businessKey,
                response.getId(),
                response.getZeebeProcessInstanceKey()
        );

        return response;
    }

    // ============================================================
    // VALIDATION / HELPERS
    // ============================================================

    private void validateInput(String customerId, BigDecimal amount) {

        if (!hasText(customerId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "customerId is required"
            );
        }

        if (amount == null || amount.signum() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "A valid amount is required"
            );
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String generateOrderId() {
        return "ORD-" + UUID.randomUUID()
                .toString().substring(0, 8);
    }

    // ============================================================
    // REQUEST / RESPONSE DTO
    // ============================================================

    public record BatchStartOrderRequest(
            Integer count,
            String orderIdPrefix,
            String businessKeyPrefix,
            String customerId,
            String customerEmail,
            BigDecimal amount,
            String shippingAddress,
            List<Map<String, Object>> items
    ) {}

    public record BatchStartResult(
            int index,
            String orderId,
            String businessKey,
            boolean success,
            String processInstanceId,
            Long zeebeProcessInstanceKey,
            String status,
            String error
    ) {}

    public record BatchStartOrderResponse(
            String processKey,
            int requested,
            int started,
            int failed,
            List<BatchStartResult> results
    ) {}
}
