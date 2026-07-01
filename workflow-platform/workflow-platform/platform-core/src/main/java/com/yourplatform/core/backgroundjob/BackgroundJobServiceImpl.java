package com.yourplatform.core.backgroundjob;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yourplatform.core.backgroundjob.dto.BackgroundJobResponse;
import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

/** Implements the generic background-job polling endpoint used by UC-10/UC-28/UC-46/UC-58. */
@Service
@RequiredArgsConstructor
public class BackgroundJobServiceImpl implements BackgroundJobService {

    private final BackgroundJobRepository backgroundJobRepository;
    private final ObjectMapper objectMapper;

    @Override
    public BackgroundJobResponse getById(UUID id) {
        // Step 1: load the job or throw a not-found error
        BackgroundJobEntity entity = backgroundJobRepository.findById(id)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Background job not found"));

        // Step 2: deserialize the result payload, if present
        Map<String, Object> result = readJson(entity.getResult());

        // Step 3: map to the response DTO
        return new BackgroundJobResponse(entity.getId(), entity.getJobType(), entity.getStatus(), result,
                entity.getErrorMessage(), entity.getCreatedAt(), entity.getCompletedAt());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> readJson(String json) {
        if (json == null) return null;
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (Exception ex) {
            return Map.of("raw", json);
        }
    }
}
