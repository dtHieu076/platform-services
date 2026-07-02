package com.yourplatform.core.backgroundjob;

import com.yourplatform.core.backgroundjob.dto.BackgroundJobResponse;
import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

/**
 * Service implementation for polling generic background jobs.
 */
@Service
@RequiredArgsConstructor
public class BackgroundJobServiceImpl implements BackgroundJobService {

    private final BackgroundJobRepository backgroundJobRepository;

    @Override
    public BackgroundJobResponse getById(UUID id) {
        // Step 1: Fetch the background job entity by ID or throw a validation exception
        // if not found
        BackgroundJobEntity entity = backgroundJobRepository.findById(id)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Background job not found"));

        // Step 2: Obtain the job processing results map directly from the entity
        Map<String, Object> result = entity.getResult();

        // Step 3: Construct and return the mapped response DTO with properly converted
        // UTC offset timestamps
        return BackgroundJobResponse.builder()
                .id(entity.getId())
                .jobType(entity.getJobType())
                .status(entity.getStatus())
                .result(result)
                .errorMessage(entity.getErrorMessage())
                .createdAt(entity.getCreatedAt() != null ? entity.getCreatedAt().atOffset(ZoneOffset.UTC) : null)
                .completedAt(entity.getCompletedAt() != null ? entity.getCompletedAt().atOffset(ZoneOffset.UTC) : null)
                .build();
    }
}