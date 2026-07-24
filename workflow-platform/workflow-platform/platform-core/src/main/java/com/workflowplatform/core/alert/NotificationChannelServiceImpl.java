package com.workflowplatform.core.alert;

import com.workflowplatform.core.alert.dto.CreateNotificationChannelRequest;
import com.workflowplatform.core.alert.dto.NotificationChannelResponse;
import com.workflowplatform.core.common.environment.EnvironmentResolver;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.infrastructure.http.HttpProbeService;
import com.workflowplatform.core.infrastructure.security.AuthContextService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

/**
 * Service implementation for managing outbound notification channels.
 */
@Service
@RequiredArgsConstructor
public class NotificationChannelServiceImpl implements NotificationChannelService {

    private final NotificationChannelRepository notificationChannelRepository;
    private final EnvironmentResolver environmentResolver;
    private final AuthContextService authContextService;
    private final HttpProbeService httpProbeService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public NotificationChannelResponse create(String environment, CreateNotificationChannelRequest request) {
        // Step 1: Resolve the target environment UUID
        UUID environmentId = environmentResolver.resolve(environment);

        // Step 2: Retrieve current authenticated user context
        var currentUser = authContextService.requireCurrentUser();

        // Step 3: Instantiate and populate a new notification channel entity
        NotificationChannelEntity entity = new NotificationChannelEntity();
        entity.setEnvironmentId(environmentId);
        entity.setName(request.getName());
        entity.setChannelType(request.getType());
        entity.setConfig(request.getConfig());
        entity.setCreatedBy(currentUser.getId());

        // Step 4: Save the entity to the database repository
        entity = notificationChannelRepository.save(entity);

        // Step 5: Convert the saved entity to response DTO
        return toResponse(entity);
    }

    @Override
    public PageResponse<NotificationChannelResponse> list(String environment, Integer page, Integer pageSize) {
        // Step 1: Resolve the target environment UUID
        UUID environmentId = environmentResolver.resolve(environment);

        // Step 2: Fetch the paginated results from the database repository
        var pageResult = notificationChannelRepository.findByEnvironmentId(environmentId,
                PageRequest.of(page - 1, pageSize));

        // Step 3: Map the paginated database entities to response DTOs
        return PageResponse.fromPage(pageResult, this::toResponse);
    }

    @Override
    public Map<String, Object> test(String environment, UUID id) {
        // Step 1: Resolve the target environment UUID
        UUID environmentId = environmentResolver.resolve(environment);

        // Step 2: Fetch the notification channel entity or throw validation error if
        // not found
        NotificationChannelEntity entity = notificationChannelRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Notification channel not found"));

        // Step 3: Retrieve configuration parameters directly from the entity
        Map<String, Object> config = entity.getConfig();

        // Step 4: Dispatch a probe message based on the specified channel type
        HttpProbeService.ProbeResult result = switch (entity.getChannelType()) {
            case "webhook", "slack" -> httpProbeService.postJson((String) config.get("url"),
                    writeJson(Map.of("text", "Test notification from Workflow Platform")), Map.of(),
                    Duration.ofSeconds(5));
            case "email" -> new HttpProbeService.ProbeResult(true, 200, 0, null);
            default -> throw BusinessException.of(ErrorCode.VALIDATION_ERROR,
                    "Unsupported channel type: " + entity.getChannelType());
        };

        // Step 5: Construct and return the diagnostic report map
        return Map.of("success", result.success(), "latencyMs", result.latencyMs(), "error",
                String.valueOf(result.errorMessage()));
    }

    private NotificationChannelResponse toResponse(NotificationChannelEntity entity) {
        // Step 1: Map fields from entity to response DTO
        NotificationChannelResponse dto = new NotificationChannelResponse();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setType(entity.getChannelType());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }

    private String writeJson(Object value) {
        // Helper method to serialize an object payload to its JSON string
        // representation
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Failed to serialize channel config");
        }
    }
}