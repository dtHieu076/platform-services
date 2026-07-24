package com.workflowplatform.core.infrastructure.sync;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.HexFormat;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@RestController
@RequestMapping("/api/v1/ingest")
@RequiredArgsConstructor
public class IngestController {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final long PERSIST_TIMEOUT_SECONDS = 30;

    private final IngestionQueue queue;
    private final ObjectMapper objectMapper;

    @Value("${platform.zeebe.webhook-secret}")
    private String webhookSecret;

    @PostMapping
    public ResponseEntity<String> ingest(
            @RequestBody String rawBody,
            @RequestHeader(value = "X-Signature", required = false) String signature) {

        // 1. Validate X-Signature header presence
        if (signature == null || signature.isBlank()) {
            log.warn("Missing X-Signature header");
            return ResponseEntity.status(401).body("Missing X-Signature");
        }

        // 2. Verify webhook secret configuration
        if (webhookSecret == null || webhookSecret.isBlank()) {
            log.error("Configuration 'platform.zeebe.webhook-secret' is not set");
            return ResponseEntity.status(500).body("Server misconfigured");
        }

        // 3. Calculate expected HMAC-SHA256
        String expected;
        try {
            expected = calculateHmacSha256(rawBody, webhookSecret);
        } catch (Exception e) {
            log.error("HMAC calculation failed", e);
            return ResponseEntity.status(500).body("HMAC error");
        }

        // 4. Securely compare signatures (Time-constant comparison)
        boolean valid = MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8));
        if (!valid) {
            log.warn("Invalid signature");
            return ResponseEntity.status(401).body("Invalid signature");
        }

        // 5. Parse raw JSON payload into individual records
        List<JsonNode> records;
        try {
            JsonNode root = objectMapper.readTree(rawBody);
            records = new ArrayList<>();
            if (root.isArray()) {
                root.forEach(records::add);
            } else {
                records.add(root);
            }
        } catch (Exception e) {
            log.warn("Invalid JSON payload: {}", e.getMessage());
            return ResponseEntity.status(400).body("Invalid JSON");
        }

        // 6. Push task to the async ingestion queue
        CompletableFuture<Void> future = new CompletableFuture<>();
        try {
            queue.put(new IngestionQueue.IngestTask(records, future));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ResponseEntity.status(503).body("Interrupted");
        }

        // 7. Wait for worker to complete persistence within timeout
        try {
            future.get(PERSIST_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            return ResponseEntity.ok("Persisted");
        } catch (TimeoutException e) {
            log.warn("Worker did not complete within {}s", PERSIST_TIMEOUT_SECONDS);
            return ResponseEntity.status(503)
                    .header("Retry-After", "10")
                    .body("Backend overloaded");
        } catch (Exception e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            log.error("Persist failed", cause);
            return ResponseEntity.status(500)
                    .body("Persist failed: " + cause.getMessage());
        }
    }

    // Generate HmacSHA256 hex string from data and key
    private String calculateHmacSha256(String data, String key) throws Exception {
        SecretKeySpec secretKey = new SecretKeySpec(
                key.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM);
        Mac mac = Mac.getInstance(HMAC_ALGORITHM);
        mac.init(secretKey);
        byte[] rawHmac = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(rawHmac);
    }
}