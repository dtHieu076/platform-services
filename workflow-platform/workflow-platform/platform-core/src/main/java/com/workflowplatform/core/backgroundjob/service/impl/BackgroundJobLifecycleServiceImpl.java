package com.workflowplatform.core.backgroundjob.service.impl;

import com.workflowplatform.core.backgroundjob.dto.response.ClaimedBackgroundJobResponse;
import com.workflowplatform.core.backgroundjob.entity.BackgroundJobEntity;
import com.workflowplatform.core.backgroundjob.entity.enums.BackgroundJobType;
import com.workflowplatform.core.backgroundjob.mapper.BackgroundJobMapper;
import com.workflowplatform.core.backgroundjob.repository.BackgroundJobRepository;
import com.workflowplatform.core.backgroundjob.service.BackgroundJobLifecycleService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BackgroundJobLifecycleServiceImpl implements BackgroundJobLifecycleService {

  private final BackgroundJobRepository repo;
  private final ClockPort clock;

  // ============================================================
  // 1. CLAIM NEXT
  // ============================================================

  @Override
  public Optional<ClaimedBackgroundJobResponse> claimNext(BackgroundJobType type) {
    Objects.requireNonNull(type, "type");

    Optional<BackgroundJobEntity> candidate = repo.findFirstQueued(type.dbValue());
    if (candidate.isEmpty()) {
      return Optional.empty();
    }

    BackgroundJobEntity job = candidate.get();
    Instant now = clock.now();

    // Entity tự check status QUEUED — throw nếu không phải
    job.start(now);

    BackgroundJobEntity saved = repo.save(job);
    return Optional.of(BackgroundJobMapper.toClaimed(saved));
  }

  // ============================================================
  // 2. COMPLETE
  // ============================================================

  @Override
  public void complete(UUID jobId, Map<String, Object> result, Integer processedCount) {
    BackgroundJobEntity job = loadOrThrow(jobId);

    // Entity tự check status RUNNING
    job.complete(result, processedCount, clock.now());

    repo.save(job);
  }

  // ============================================================
  // 3. FAIL
  // ============================================================

  @Override
  public void fail(UUID jobId, String errorMessage) {
    BackgroundJobEntity job = loadOrThrow(jobId);

    // Entity tự check "chưa terminal"
    job.fail(errorMessage, clock.now());

    repo.save(job);
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private BackgroundJobEntity loadOrThrow(UUID jobId) {
    return repo.findById(jobId)
        .orElseThrow(
            () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Background job not found"));
  }
}
