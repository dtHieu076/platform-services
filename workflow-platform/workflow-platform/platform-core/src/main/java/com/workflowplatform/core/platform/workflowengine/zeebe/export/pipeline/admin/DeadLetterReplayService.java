package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.admin;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.dto.request.IngestZeebeRecordBatchRequest;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportDeadLetterEntity;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.repository.ZeebeExportDeadLetterRepository;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.service.IngestZeebeRecordBatchService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Replay dead letter: đọc payload đã lưu, tái tạo record, đẩy lại qua Ingest pipeline. Sau khi
 * thành công, mark {@code resolvedAt}.
 *
 * <p>Đây là cơ chế giải phóng checkpoint kẹt khi 1 record lỗi chặn toàn bộ vShard.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeadLetterReplayService {

  private final ZeebeExportDeadLetterRepository repo;
  private final IngestZeebeRecordBatchService ingestService;
  private final ObjectMapper objectMapper;

  /**
   * Replay 1 dead letter. Idempotent theo {@code resolvedAt}: nếu đã resolve thì trả về ngay, không
   * làm gì.
   */
  @Transactional
  public ReplayResult replay(UUID deadLetterId) {
    Objects.requireNonNull(deadLetterId, "deadLetterId");

    ZeebeExportDeadLetterEntity dl =
        repo.findById(deadLetterId)
            .orElseThrow(
                () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "DEAD_LETTER_NOT_FOUND"));

    if (dl.getResolvedAt() != null) {
      return new ReplayResult(deadLetterId, false, dl.getRetryCount(), "already_resolved");
    }

    try {
      String payloadJson = objectMapper.writeValueAsString(new Object[] {dl.getPayload()});

      var request = new IngestZeebeRecordBatchRequest(payloadJson, null);
      ingestService.replayInternal(dl.getWalSequence(), request);

      dl.setResolvedAt(Instant.now());
      dl.setRetryCount(dl.getRetryCount() + 1);
      repo.save(dl);

      log.info(
          "dead_letter_replayed id={} seq={} valueType={} retry={}",
          deadLetterId,
          dl.getWalSequence(),
          dl.getValueType(),
          dl.getRetryCount());

      return new ReplayResult(deadLetterId, true, dl.getRetryCount(), null);

    } catch (JsonProcessingException e) {
      log.error(
          "dead_letter_replay_serialize_failed id={} error={}", deadLetterId, e.getMessage(), e);
      throw new IllegalStateException("DEAD_LETTER_REPLAY_SERIALIZE_FAILED", e);
    } catch (RuntimeException e) {
      log.error("dead_letter_replay_failed id={} error={}", deadLetterId, e.getMessage(), e);
      throw e;
    }
  }

  /** Bulk replay tất cả dead letters chưa resolve của một valueType. */
  @Transactional
  public BulkReplayResult replayAll(String valueType, int limit) {
    var page =
        repo.findByResolvedAtIsNullOrderByFailedAtDesc(
            org.springframework.data.domain.PageRequest.of(0, Math.min(limit, 500)));

    int attempted = 0;
    int succeeded = 0;
    for (var dl : page) {
      if (valueType != null && !valueType.equalsIgnoreCase(dl.getValueType())) continue;
      attempted++;
      try {
        replay(dl.getId());
        succeeded++;
      } catch (RuntimeException e) {
        log.warn("bulk_replay_item_failed id={} error={}", dl.getId(), e.getMessage());
      }
    }
    return new BulkReplayResult(attempted, succeeded);
  }

  public record ReplayResult(UUID deadLetterId, boolean replayed, int retryCount, String reason) {}

  public record BulkReplayResult(int attempted, int succeeded) {}
}
