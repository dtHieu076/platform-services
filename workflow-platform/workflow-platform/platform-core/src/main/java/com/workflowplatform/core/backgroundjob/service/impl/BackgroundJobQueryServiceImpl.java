package com.workflowplatform.core.backgroundjob.service.impl;

import com.workflowplatform.core.backgroundjob.dto.request.ListBackgroundJobsRequest;
import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobDetailsResponse;
import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobPageResponse;
import com.workflowplatform.core.backgroundjob.entity.BackgroundJobEntity;
import com.workflowplatform.core.backgroundjob.entity.enums.BackgroundJobStatus;
import com.workflowplatform.core.backgroundjob.mapper.BackgroundJobMapper;
import com.workflowplatform.core.backgroundjob.repository.BackgroundJobItemRepository;
import com.workflowplatform.core.backgroundjob.repository.BackgroundJobRepository;
import com.workflowplatform.core.backgroundjob.service.BackgroundJobQueryService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.CachePort;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BackgroundJobQueryServiceImpl implements BackgroundJobQueryService {

  private static final String PROGRESS_CACHE_PREFIX = "job:progress:";

  private final BackgroundJobRepository jobs;
  private final BackgroundJobItemRepository items;
  private final CachePort cache;

  // ============================================================
  // 1. GET BY ID
  // ============================================================

  @Override
  public BackgroundJobDetailsResponse getById(UUID jobId) {
    BackgroundJobEntity entity =
        jobs.findById(jobId)
            .orElseThrow(
                () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Background job not found"));

    Map<String, Object> result = entity.getResult();

    int matched = countResult(result, "matchedCount");
    int affected = countEntity(entity.getAffectedCount(), result, "affectedCount");
    int failed = countEntity(entity.getFailedCount(), result, "failedCount");

    // Fallback: nếu result null và payload có instanceIds → matched = size
    if (result == null && entity.getPayload().get("instanceIds") instanceof List<?> list) {
      matched = list.size();
    }

    int processed = n(entity.getProcessedCount());
    if (BackgroundJobStatus.RUNNING.equals(entity.statusEnum())) {
      // Đọc progress cache nếu có
      cache
          .get(PROGRESS_CACHE_PREFIX + jobId, Long.class)
          .ifPresent(
              cachedValue -> {
                // Ghi đè — nhưng cần biến effect. Dùng cách khác bên dưới.
              });
      var cached = cache.get(PROGRESS_CACHE_PREFIX + jobId, Long.class);
      if (cached.isPresent()) {
        processed = cached.get().intValue();
      }
    }

    double progress = matched > 0 ? Math.min(100.0, processed * 100.0 / matched) : 0.0;

    return BackgroundJobMapper.toDetails(entity, matched, processed, progress);
  }

  // ============================================================
  // 2. LIST
  // ============================================================

  @Override
  public BackgroundJobPageResponse list(ListBackgroundJobsRequest request) {
    Objects.requireNonNull(request, "request");

    var pageable =
        PageRequest.of(
            request.safePage() - 1,
            request.safePageSize(),
            sort(request.safeSortBy(), request.safeSortDir()));

    var page = jobs.findAll(pageable);

    List<BackgroundJobDetailsResponse> items =
        page.getContent().stream()
            .map(
                e -> {
                  int matched = countResult(e.getResult(), "matchedCount");
                  int processed = n(e.getProcessedCount());
                  if (BackgroundJobStatus.RUNNING.equals(e.statusEnum())) {
                    var cached = cache.get(PROGRESS_CACHE_PREFIX + e.getId(), Long.class);
                    if (cached.isPresent()) {
                      processed = cached.get().intValue();
                    }
                  }
                  double progress =
                      matched > 0 ? Math.min(100.0, processed * 100.0 / matched) : 0.0;
                  return BackgroundJobMapper.toDetails(e, matched, processed, progress);
                })
            .toList();

    return new BackgroundJobPageResponse(
        items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }

  // ============================================================
  // 3. WRITE CSV LOG
  // ============================================================

  @Override
  public void writeLogCsv(UUID jobId, OutputStream out) throws IOException {
    if (jobs.findById(jobId).isEmpty()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Không tìm thấy tác vụ chạy nền");
    }

    try (BufferedWriter writer =
            new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8));
        var stream = items.streamByJobId(jobId)) {

      writer.write("itemId,itemKey,status,errorMessage,processedAt");
      writer.newLine();

      stream.forEach(
          item -> {
            try {
              String error =
                  item.getErrorMessage() == null
                      ? ""
                      : "\"" + item.getErrorMessage().replace("\"", "\"\"") + "\"";
              writer.write(
                  String.format(
                      "%s,%s,%s,%s,%s",
                      item.getId(),
                      item.getItemKey(),
                      item.getStatus(),
                      error,
                      item.getProcessedAt()));
              writer.newLine();
            } catch (IOException e) {
              throw new UncheckedIOException(e);
            }
          });

      writer.flush();
    } catch (UncheckedIOException e) {
      throw e.getCause();
    }
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private static int countResult(Map<String, Object> map, String key) {
    return map != null && map.get(key) instanceof Number n ? n.intValue() : 0;
  }

  private static int countEntity(Integer entityValue, Map<String, Object> result, String key) {
    if (entityValue != null) {
      return entityValue;
    }
    return countResult(result, key);
  }

  private static int n(Integer value) {
    return value == null ? 0 : value;
  }

  private static Sort sort(String sortBy, String sortDir) {
    Sort.Direction direction =
        "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
    return Sort.by(direction, sortBy);
  }
}
