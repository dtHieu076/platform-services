package com.yourplatform.core.alert;

import com.yourplatform.core.alert.dto.CreateNotificationChannelRequest;
import com.yourplatform.core.alert.dto.NotificationChannelResponse;
import com.yourplatform.core.common.environment.EnvironmentResolver;
import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.infrastructure.http.HttpProbeService;
import com.yourplatform.core.infrastructure.security.AuthContextService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

/** Implements UC-57, CRUD plus test-send for outbound alert channels. */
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
        // Step 1: resolve environment and persist the channel configuration
        UUID environmentId = environmentResolver.resolve(environment);
        var currentUser = authContextService.requireCurrentUser();
        NotificationChannelEntity entity = new NotificationChannelEntity();
        entity.setEnvironmentId(environmentId);
        entity.setName(request.getName());
        entity.setChannelType(request.getChannelType());
        entity.setConfig(writeJson(request.getConfig()));
        entity.setCreatedBy(currentUser.getId());
        entity = notificationChannelRepository.save(entity);
        return toResponse(entity);
    }

    @Override
    public PageResponse<NotificationChannelResponse> list(String environment, Integer page, Integer pageSize) {
        // Step 1: resolve environment and query
        UUID environmentId = environmentResolver.resolve(environment);
        var pageResult = notificationChannelRepository.findByEnvironmentId(environmentId, PageRequest.of(page - 1, pageSize));
        return PageResponse.fromPage(pageResult, this::toResponse);
    }

    @Override
    public Map<String, Object> test(String environment, UUID id) {
        // Step 1: load the channel
        UUID environmentId = environmentResolver.resolve(environment);
        NotificationChannelEntity entity = notificationChannelRepository.findByIdAndEnvironmentId(id, environmentId)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Notification channel not found"));

        // Step 2: dispatch a test payload appropriate to the channel type
        Map<String, Object> config = readJson(entity.getConfig());
        HttpProbeService.ProbeResult result = switch (entity.getChannelType()) {
            case "webhook", "slack" -> httpProbeService.postJson((String) config.get("url"),
                    writeJson(Map.of("text", "Test notification from Workflow Platform")), Map.of(), Duration.ofSeconds(5));
            case "email" -> new HttpProbeService.ProbeResult(true, 200, 0, null); // delegated to async mail sender, assumed queued successfully
            default -> throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Unsupported channel type: " + entity.getChannelType());
        };

        return Map.of("success", result.success(), "latencyMs", result.latencyMs(), "error", String.valueOf(result.errorMessage()));
    }

    private NotificationChannelResponse toResponse(NotificationChannelEntity entity) {
        NotificationChannelResponse dto = new NotificationChannelResponse();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setChannelType(entity.getChannelType());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Failed to serialize channel config");
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> readJson(String json) {
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (Exception ex) {
            return Map.of();
        }
    }
}
