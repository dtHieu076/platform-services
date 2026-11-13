package com.workflowplatform.core.selfhealing.agents.bpmnreview.intake;

import com.workflowplatform.core.selfhealing.domain.bpmn.entity.BpmnReviewEntity;
import com.workflowplatform.core.selfhealing.domain.bpmn.enums.BpmnReviewTrigger;
import com.workflowplatform.core.selfhealing.repository.BpmnReviewRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Cổng vào duy nhất cho mọi lỗi/warning BPMN từ UI hoặc deploy path.
 *
 * <p>Chỉ tạo {@link BpmnReviewEntity} status {@code PENDING} và trả ID ngay. Việc analyze do {@code
 * BpmnReviewRunner} poll mỗi 10s thực hiện — không dùng thread async trong hot path request.
 *
 * <p><b>Dedup 2 lớp:</b>
 *
 * <ol>
 *   <li><b>Application:</b> query 5 phút gần nhất (fast path, tránh roundtrip DB trong trường hợp
 *       phổ biến user bấm validate 2 lần).
 *   <li><b>Database:</b> partial unique index {@code uq_bpmn_reviews_error_intake_inflight} trên
 *       (env, hash, trigger) WHERE {@code completed_at IS NULL} — safety net cho race và cho review
 *       chạy quá 5 phút (LLM chậm).
 * </ol>
 *
 * <p><b>Warning vs error:</b> warning dùng trigger {@code VALIDATE_WARNING} riêng, không dùng chung
 * {@code VALIDATE_FAILED}. Lý do chi tiết xem Javadoc {@link BpmnReviewTrigger#VALIDATE_WARNING}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BpmnErrorIntakeService {

  private static final Duration DEDUP_WINDOW = Duration.ofMinutes(5);

  private final BpmnReviewRepository reviews;
  private final ClockPort clock;
  private final TransactionTemplate tx;

  public UUID intakeValidateFailure(UUID envId, String rawXml, List<String> errors, UUID actorId) {
    return submit(
        envId,
        rawXml,
        BpmnReviewTrigger.VALIDATE_FAILED,
        BpmnErrorContext.forValidate(errors, actorId));
  }

  public UUID intakeDeployFailure(UUID envId, String rawXml, String zeebeError, UUID actorId) {
    return submit(
        envId,
        rawXml,
        BpmnReviewTrigger.DEPLOY_FAILED,
        BpmnErrorContext.forDeploy(zeebeError, actorId));
  }

  public UUID intakeSyntaxFailure(UUID envId, String rawXml, String parseError, UUID actorId) {
    return submit(
        envId,
        rawXml,
        BpmnReviewTrigger.SYNTAX_ERROR,
        BpmnErrorContext.forSyntax(parseError, actorId));
  }

  /**
   * Trả {@code null} khi {@code warnings} rỗng — early-return theo business rule (không có gì để
   * review), <b>không phải failure</b>. Ngược lại trả UUID review mới hoặc review trùng (nếu dedup
   * hit).
   */
  public UUID intakeValidateWarnings(
      UUID envId, String rawXml, List<String> warnings, UUID actorId) {
    if (warnings == null || warnings.isEmpty()) return null;
    return submit(
        envId,
        rawXml,
        BpmnReviewTrigger.VALIDATE_WARNING,
        BpmnErrorContext.forWarnings(warnings, actorId));
  }

  private UUID submit(UUID envId, String rawXml, BpmnReviewTrigger trigger, BpmnErrorContext ctx) {

    String xml = rawXml == null ? "" : rawXml;
    String xmlHash = sha256(xml);
    Instant since = clock.now().minus(DEDUP_WINDOW);

    // ── Fast path: application-level dedup ──
    Optional<BpmnReviewEntity> existing = findRecent(envId, xmlHash, trigger, since);
    if (existing.isPresent()) {
      log.info(
          "bpmn_error_intake_dedup source={} trigger={} reviewId={}",
          ctx.source(),
          trigger,
          existing.get().getId());
      return existing.get().getId();
    }

    // ── Insert; partial unique index bắt TOCTOU race ──
    try {
      UUID reviewId =
          tx.execute(status ->
              reviews
                  .save(
                      BpmnReviewEntity.createForError(
                          envId, trigger, xml, xmlHash, ctx.toMap(), clock.now()))
                  .getId());

      log.info(
          "bpmn_error_intake source={} trigger={} reviewId={}", ctx.source(), trigger, reviewId);

      // KHÔNG kick async analyze. BpmnReviewRunner poll PENDING mỗi 10s —
      // tránh common ForkJoinPool + tránh thread thừa với runner.
      return reviewId;

    } catch (DataIntegrityViolationException ex) {
      // Index thắng → concurrent insert đã tạo review trước. Re-fetch để trả
      // cùng reviewId — caller thấy idempotent.
      Optional<BpmnReviewEntity> winner = findRecent(envId, xmlHash, trigger, since);
      if (winner.isPresent()) {
        log.info(
            "bpmn_error_intake_race_converged source={} trigger={} reviewId={}",
            ctx.source(),
            trigger,
            winner.get().getId());
        return winner.get().getId();
      }
      log.warn(
          "bpmn_error_intake_race_no_winner source={} trigger={} cause={}",
          ctx.source(),
          trigger,
          ex.getMostSpecificCause().getMessage());
      return null;

    } catch (RuntimeException ex) {
      log.warn(
          "bpmn_error_intake_persist_failed source={} trigger={} error={}",
          ctx.source(),
          trigger,
          ex.getMessage());
      return null;
    }
  }

  private Optional<BpmnReviewEntity> findRecent(
      UUID envId, String xmlHash, BpmnReviewTrigger trigger, Instant since) {
    return reviews
        .findFirstByEnvironmentIdAndRawBpmnHashAndTriggerInAndCreatedAtAfterOrderByCreatedAtDesc(
            envId, xmlHash, List.of(trigger), since);
  }

  private static String sha256(String input) {
    try {
      byte[] d =
          MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(d);
    } catch (Exception e) {
      throw new IllegalStateException("SHA_256_FAILED", e);
    }
  }
}
