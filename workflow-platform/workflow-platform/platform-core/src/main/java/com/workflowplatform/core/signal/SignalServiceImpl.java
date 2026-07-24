package com.workflowplatform.core.signal;

import com.workflowplatform.core.common.audit.AuditLogWriter;
import com.workflowplatform.core.common.environment.EnvironmentResolver;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.infrastructure.security.AuthContextService;
import com.workflowplatform.core.infrastructure.zeebe.ZeebeCommandService;
import com.workflowplatform.core.signal.dto.BroadcastSignalRequest;
import com.workflowplatform.core.signal.dto.BroadcastSignalResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Default implementation of {@link SignalService}.
 *
 * <p>
 * Auth policy mirrors {@code MessageServiceImpl}: any authenticated
 * principal (JWT user or API-key service) may broadcast signals.
 * Fine-grained permissions are not enforced in the MVP.
 *
 * <p>
 * Note on subscriberCount: Zeebe's {@code BroadcastSignalResponse}
 * only exposes the signal key, not a subscriber count — the field is
 * populated here as {@code null}, and callers must not rely on it for
 * observability. A future enhancement could query Zeebe's exporter
 * records to fill it in.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SignalServiceImpl implements SignalService {

    private final ZeebeCommandService zeebeCommandService;
    private final EnvironmentResolver environmentResolver;
    private final AuthContextService authContextService;
    private final AuditLogWriter auditLogWriter;

    @Override
    public BroadcastSignalResponse broadcast(String environment, BroadcastSignalRequest request) {
        // Step 1: Validate request and resolve environment context
        if (request.getName() == null || request.getName().isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR,
                    "Signal name is required");
        }
        UUID environmentId = environmentResolver.resolve(environment);

        // Step 2: Require an authenticated principal
        boolean hasUser = authContextService.getCurrentUser().isPresent();
        boolean hasService = authContextService.getCurrentServicePrincipal().isPresent();
        if (!hasUser && !hasService) {
            throw BusinessException.of(ErrorCode.UNAUTHENTICATED,
                    "Authenticated principal required to broadcast signals");
        }

        // Step 3: Dispatch to Zeebe
        long signalKey = zeebeCommandService.broadcastSignal(
                request.getName(),
                request.getVariables());
        Instant broadcastedAt = Instant.now();
        log.info("Signal '{}' broadcasted (signalKey={})",
                request.getName(), signalKey);

        // Step 4: Audit log
        auditLogWriter.write(environmentId, "signal.broadcast", "signal",
                String.valueOf(signalKey), request.getName(),
                null,
                Map.of("name", request.getName()),
                null);

        // Step 5: Build response (subscriberCount is not exposed by Zeebe)
        return BroadcastSignalResponse.builder()
                .signalKey(signalKey)
                .subscriberCount(null)
                .broadcastedAt(broadcastedAt)
                .build();
    }
}