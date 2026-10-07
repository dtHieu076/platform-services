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

@RestController
@RequestMapping("/api/orders")
public class OrderController {

  private static final Logger LOG = LoggerFactory.getLogger(OrderController.class);

  /** BPMN process id — phải khớp <bpmn:process id="..."> trong file BPMN. */
  private static final String PROCESS_KEY = "order-fulfillment-v2";

  private final WorkflowPlatformClient client;

  public OrderController(WorkflowPlatformClient client) {
    this.client = client;
  }

  @PostMapping
  public ResponseEntity<ProcessInstanceResponse> startOrder(@RequestBody StartOrderRequest req) {

    // 1. Chuẩn hóa dữ liệu — orderId có thể để trống cho tiện demo.
    String orderId =
        (req.orderId() != null && !req.orderId().isBlank())
            ? req.orderId()
            : "ORD-" + UUID.randomUUID().toString().substring(0, 8);
    String businessKey =
        (req.businessKey() != null && !req.businessKey().isBlank()) ? req.businessKey() : orderId;

    // 2. Gom biến đúng theo những gì BPMN/handler đang đọc.
    Map<String, Object> variables = new HashMap<>();
    variables.put("orderId", orderId);
    variables.put("customerId", req.customerId());
    variables.put("customerEmail", req.customerEmail());
    variables.put("amount", req.amount());
    variables.put("shippingAddress", req.shippingAddress());
    variables.put("items", req.items() == null ? List.of() : req.items());

    LOG.info(
        "[ORDER] Starting process '{}' businessKey={} orderId={} amount={}",
        PROCESS_KEY,
        businessKey,
        orderId,
        req.amount());

    // 3. Build request + gọi SDK.
    StartProcessInstanceRequest sdkRequest =
        StartProcessInstanceRequest.builder()
            .processKey(PROCESS_KEY)
            .businessKey(businessKey)
            .variables(variables)
            .callerReference("fraud-service-demo")
            .build();

    ProcessInstanceResponse response = client.processInstance().start(sdkRequest);

    LOG.info(
        "[ORDER] Started instance id={} zeebeKey={} status={}",
        response.getId(),
        response.getZeebeProcessInstanceKey(),
        response.getStatus());

    return ResponseEntity.accepted().body(response);
  }
}
