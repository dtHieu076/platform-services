package com.fraud_service_demo.api;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint test-mode CHỈ dùng cho demo self-healing.
 *
 * <p>Cho phép "đầu độc" payload trước khi start workflow để kích hoạt các failure
 * scenario có chủ đích:
 *
 * <ul>
 *   <li>AMOUNT_AS_STRING: amount bị đổi thành "NOT_A_NUMBER" → SDK không parse được
 *       BigDecimal → VariableTypeException → JOB_FAILED với TYPE_DRIFT evidence
 *       → agent đề xuất update_variable (MEDIUM risk, cần approval).
 * </ul>
 *
 * <p><b>Không bật trên production</b> — chỉ service demo.
 */
@RestController
@RequestMapping("/api/test")
public class DemoTestController {

    public enum Mode {
        NONE,
        AMOUNT_AS_STRING
    }

    private static final AtomicReference<Mode> MODE = new AtomicReference<>(Mode.NONE);

    @PostMapping("/poison")
    public Map<String, Object> setPoison(@RequestParam String mode) {
        Mode next;
        try {
            next = Mode.valueOf(mode.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return Map.of(
                    "error", "INVALID_MODE",
                    "allowed", java.util.List.of(Mode.values()),
                    "received", mode);
        }
        MODE.set(next);
        return Map.of("poisonMode", next.name(), "setAt", Instant.now().toString());
    }

    @GetMapping("/poison")
    public Map<String, Object> getPoison() {
        return Map.of("poisonMode", MODE.get().name());
    }

    /** Called by OrderControllerV2 before putting variables into workflow. */
    public static Mode current() {
        return MODE.get();
    }
}