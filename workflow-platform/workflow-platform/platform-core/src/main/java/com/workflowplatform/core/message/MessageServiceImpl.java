package com.workflowplatform.core.message;

import com.workflowplatform.core.common.audit.AuditLogWriter;
import com.workflowplatform.core.common.environment.EnvironmentResolver;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.infrastructure.security.AuthContextService;
import com.workflowplatform.core.infrastructure.zeebe.ZeebeCommandService;
import com.workflowplatform.core.message.dto.PublishMessageRequest;
import com.workflowplatform.core.message.dto.PublishMessageResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Default implementation of {@link MessageService}.
 *
 * <p>
 * Auth policy: any authenticated caller (JWT user or API-key service)
 * may publish messages. Fine-grained per-message-name permissions are
 * NOT enforced in the MVP — matching the BPMN model, whose Message
 * Events are declared inside a process definition and therefore already
 * governed by the owning team's process permissions.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final ZeebeCommandService zeebeCommandService;
    private final EnvironmentResolver environmentResolver;
    private final AuthContextService authContextService;
    private final AuditLogWriter auditLogWriter;

    @Override
    public PublishMessageResponse publish(String environment, PublishMessageRequest request) {
        // Step 1: Validate request and resolve environment context
        if (request.getName() == null || request.getName().isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR,
                    "Message name is required");
        }
        UUID environmentId = environmentResolver.resolve(environment);

        // Step 2: Require an authenticated principal (user or service)
        // — the Platform never accepts anonymous messages.
        boolean hasUser = authContextService.getCurrentUser().isPresent();
        boolean hasService = authContextService.getCurrentServicePrincipal().isPresent();
        if (!hasUser && !hasService) {
            throw BusinessException.of(ErrorCode.UNAUTHENTICATED,
                    "Authenticated principal required to publish messages");
        }

        // Step 3: Dispatch to Zeebe
        long messageKey = zeebeCommandService.publishMessage(
                request.getName(),
                request.getCorrelationKey(),
                request.getVariables(),
                request.getTimeToLive(),
                request.getMessageId());
        Instant publishedAt = Instant.now();
        log.info("Message '{}' published (correlationKey='{}', messageKey={})",
                request.getName(), request.getCorrelationKey(), messageKey);

        // Step 4: Audit log for traceability
        auditLogWriter.write(environmentId, "message.publish", "message",
                String.valueOf(messageKey), request.getName(),
                null,
                Map.of(
                        "name", request.getName(),
                        "correlationKey", request.getCorrelationKey() == null ? "" : request.getCorrelationKey(),
                        "messageId", request.getMessageId() == null ? "" : request.getMessageId()),
                null);

        // Step 5: Build and return response
        return PublishMessageResponse.builder()
                .messageKey(messageKey)
                .publishedAt(publishedAt)
                .build();
    }
}