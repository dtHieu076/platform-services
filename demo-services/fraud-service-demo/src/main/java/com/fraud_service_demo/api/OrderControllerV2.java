package com.fraud_service_demo.api;

import com.workflowplatform.sdk.client.WorkflowPlatformClient;
import com.workflowplatform.sdk.dto.process.ProcessInstanceResponse;
import com.workflowplatform.sdk.dto.process.StartProcessInstanceRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Entry point cho BPMN mới {@code order-purchase} (có webhook payment).
 * Tách riêng khỏi {@link OrderController} để test flow cũ không bị ảnh hưởng.
 */
@RestController
@RequestMapping("/api/orders/v2")
public class OrderControllerV2 {

    private static final Logger LOG = LoggerFactory.getLogger(OrderControllerV2.class);
    private static final String PROCESS_KEY = "order-purchase-v3";

    private final WorkflowPlatformClient client;

    public OrderControllerV2(WorkflowPlatformClient client) {
        this.client = client;
    }

    @PostMapping
    public ResponseEntity<ProcessInstanceResponse> startOrder(@RequestBody StartOrderRequest req) {

        String orderId = (req.orderId() != null && !req.orderId().isBlank())
                ? req.orderId()
                : "ORD-" + UUID.randomUUID().toString().substring(0, 8);
        String businessKey = (req.businessKey() != null && !req.businessKey().isBlank())
                ? req.businessKey()
                : orderId;

        Map<String, Object> variables = new HashMap<>();
        variables.put("orderId", orderId);
        variables.put("customerId", req.customerId());
        variables.put("customerEmail", req.customerEmail());
        variables.put("shippingAddress", req.shippingAddress());
        variables.put("items", req.items() == null ? List.of() : req.items());

        // DEMO POISON: đổi amount thành String để trigger VariableTypeException
        // ở fraud-service worker (parse BigDecimal). Xem DemoTestController.
        if (DemoTestController.current() == DemoTestController.Mode.AMOUNT_AS_STRING) {
            variables.put("amount", "NOT_A_NUMBER");
            LOG.warn("[ORDER-V2] DEMO POISON ACTIVE — amount forced to 'NOT_A_NUMBER'"
                    + " (original amount={})", req.amount());
        } else {
            variables.put("amount", req.amount());
        }

        LOG.info("[ORDER-V2] Starting process '{}' businessKey={} orderId={} amount={}",
                PROCESS_KEY, businessKey, orderId, req.amount());

        StartProcessInstanceRequest sdkRequest = StartProcessInstanceRequest.builder()
                .processKey(PROCESS_KEY)
                .businessKey(businessKey)
                .variables(variables)
                .callerReference("fraud-service-demo")
                .build();

        ProcessInstanceResponse response = client.processInstance().start(sdkRequest);

        LOG.info("[ORDER-V2] Started instance id={} zeebeKey={} status={}",
                response.getId(), response.getZeebeProcessInstanceKey(), response.getStatus());

        return ResponseEntity.accepted().body(response);
    }
}