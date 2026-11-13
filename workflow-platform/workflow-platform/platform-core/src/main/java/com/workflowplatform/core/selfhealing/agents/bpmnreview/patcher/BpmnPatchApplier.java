package com.workflowplatform.core.selfhealing.agents.bpmnreview.patcher;

import com.workflowplatform.core.processdefinition.dto.response.ValidateBpmnResponse;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionVersionEntity;
import com.workflowplatform.core.processdefinition.integration.BpmnValidatorPort;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionVersionRepository;
import com.workflowplatform.core.selfhealing.agents.bpmnreview.rules.BpmnAntiPatternRule;
import com.workflowplatform.core.selfhealing.agents.bpmnreview.rules.BpmnAntiPatternRuleRegistry;
import com.workflowplatform.core.selfhealing.api.dto.response.FullPatchResponse;
import com.workflowplatform.core.selfhealing.domain.bpmn.entity.BpmnFindingEntity;
import com.workflowplatform.core.selfhealing.domain.bpmn.entity.BpmnReviewEntity;
import com.workflowplatform.core.selfhealing.domain.bpmn.enums.FindingReviewStatus;
import com.workflowplatform.core.selfhealing.domain.bpmn.vo.AntiPatternDetection;
import com.workflowplatform.core.selfhealing.domain.bpmn.vo.BpmnPatchOperation;
import com.workflowplatform.core.selfhealing.domain.bpmn.vo.BpmnSnapshot;
import com.workflowplatform.core.selfhealing.integration.bpmn.BpmnSnapshotParserPort;
import com.workflowplatform.core.selfhealing.repository.BpmnFindingRepository;
import com.workflowplatform.core.selfhealing.repository.BpmnReviewRepository;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BpmnPatchApplier {

  private final BpmnFindingRepository findings;
  private final BpmnReviewRepository reviews;
  private final ProcessDefinitionVersionRepository versions;
  private final BpmnSnapshotParserPort parser;
  private final BpmnAntiPatternRuleRegistry rulesRegistry;
  private final List<BpmnAntiPatternRule> allRules;
  private final BpmnPatcher patcher;
  private final BpmnValidatorPort validator;

  // ============================================================
  // PREVIEW (legacy — không có currentXml, dùng XML gốc trong DB)
  // ============================================================

  @Transactional(readOnly = true)
  public BpmnPatchResult preview(UUID envId, UUID findingId) {
    BpmnFindingEntity finding = loadFindingForEnv(envId, findingId);
    String originalXml = loadOriginalXml(envId, findingId);

    return preview(envId, findingId, originalXml);
  }

  // ============================================================
  // PREVIEW (incremental — nhận XML hiện tại của user)
  // ============================================================

  @Transactional(readOnly = true)
  public BpmnPatchResult preview(UUID envId, UUID findingId, String currentXml) {
    BpmnFindingEntity finding = loadFindingForEnv(envId, findingId);

    String effectiveXml =
        (currentXml == null || currentXml.isBlank())
            ? loadOriginalXml(envId, findingId)
            : currentXml;

    BpmnSnapshot snapshot;
    try {
      snapshot = parser.parse(effectiveXml);
    } catch (RuntimeException e) {
      return BpmnPatchResult.fail("PARSE_FAILED: " + e.getMessage(), List.of());
    }

    BpmnAntiPatternRule rule = findRule(finding.getRuleId());
    if (rule == null) {
      return BpmnPatchResult.fail("UNKNOWN_RULE:" + finding.getRuleId(), List.of());
    }

    List<BpmnPatchOperation> operations = rule.patch(snapshot, toDetection(rule, finding));
    if (operations.isEmpty()) {
      return BpmnPatchResult.fail(
          "RULE_NOT_AUTO_PATCHABLE:" + finding.getRuleId(),
          List.of("Rule '" + finding.getRuleId() + "' requires manual fix"));
    }

    BpmnPatchResult patchResult = patcher.apply(effectiveXml, operations);
    if (!patchResult.success()) {
      return patchResult;
    }

    ValidateBpmnResponse validation = validator.validate(patchResult.newBpmnXml());
    if (!validation.valid()) {
      return BpmnPatchResult.fail(
          "PATCH_PRODUCES_INVALID_BPMN: " + String.join("; ", validation.errors()),
          patchResult.warnings());
    }

    BpmnSnapshot newSnapshot = parser.parse(patchResult.newBpmnXml());
    boolean targetGone =
        rulesRegistry.detectAll(newSnapshot).stream()
            .noneMatch(d ->
                d.spec().ruleId().equals(finding.getRuleId())
                    && d.elementId().equals(finding.getElementId()));
    if (!targetGone) {
      return BpmnPatchResult.fail(
          "PATCH_DID_NOT_RESOLVE_ANTI_PATTERN:" + finding.getRuleId(), patchResult.warnings());
    }

    // Xoá TODO marker của finding vừa patch — các finding khác giữ nguyên
    String cleanedXml = removeTodoMarker(patchResult.newBpmnXml(), findingId);

    log.info(
        "bpmn_patch_apply_incremental findingId={} ruleId={} ops={}",
        findingId,
        finding.getRuleId(),
        operations.size());

    return BpmnPatchResult.ok(cleanedXml, patchResult.appliedOperations(), patchResult.warnings());
  }

  // ============================================================
  // PREVIEW FULL — liệt kê findings, chèn TODO marker, KHÔNG auto-patch
  // ============================================================

  @Transactional(readOnly = true)
  public FullPatchResponse previewFull(UUID envId, UUID reviewId) {
    BpmnReviewEntity review =
        reviews
            .findById(reviewId)
            .orElseThrow(
                () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Review not found"));

    String originalXml;
    if (review.getProcessDefinitionVersionId() != null) {
      originalXml =
          versions.findById(review.getProcessDefinitionVersionId()).orElseThrow().getBpmnContent();
    } else {
      originalXml = review.getRawBpmnXml();
    }
    if (originalXml == null || originalXml.isBlank()) {
      return FullPatchResponse.fail("BPMN XML rỗng");
    }

    List<BpmnFindingEntity> findingList =
        findings.findByReviewIdOrderByPriorityAscCreatedAtAsc(reviewId);

    BpmnSnapshot snapshot;
    try {
      snapshot = parser.parse(originalXml);
    } catch (RuntimeException e) {
      return FullPatchResponse.fail("Không parse được XML: " + e.getMessage());
    }

    // Chèn TODO marker cho từng finding OPEN — để user thấy vị trí lỗi
    String xmlWithTodo = originalXml;
    List<FullPatchResponse.AppliedFix> applied = new ArrayList<>();
    List<FullPatchResponse.PendingFix> pending = new ArrayList<>();

    for (BpmnFindingEntity f : findingList) {
      if (f.getReviewStatus() == FindingReviewStatus.DISMISSED) continue;

      if (f.getReviewStatus() == FindingReviewStatus.ACCEPTED) {
        applied.add(new FullPatchResponse.AppliedFix(f.getId().toString(), f.getTitle()));
        continue;
      }

      BpmnAntiPatternRule rule = findRule(f.getRuleId());
      boolean canAutoPatch = false;
      if (rule != null) {
        try {
          canAutoPatch = !rule.patch(snapshot, toDetection(rule, f)).isEmpty();
        } catch (Exception ignored) {
        }
      }

      // Chỉ chèn marker cho finding có elementId
      if (f.getElementId() != null && !f.getElementId().isBlank()) {
        xmlWithTodo = injectTodoMarker(xmlWithTodo, f);
      }

      pending.add(
          new FullPatchResponse.PendingFix(
              f.getId().toString(),
              f.getTitle(),
              f.getSeverity() == null ? "MEDIUM" : f.getSeverity().name(),
              canAutoPatch,
              f.getSuggestedPatch()));
    }

    return FullPatchResponse.ok(xmlWithTodo, applied, pending);
  }

  // ============================================================
  // INTERNAL
  // ============================================================

  private AntiPatternDetection toDetection(BpmnAntiPatternRule rule, BpmnFindingEntity f) {
    return new AntiPatternDetection(
        rule.spec(), f.getElementId(), f.getElementName(), f.getTitle(), f.getSuggestedPatch());
  }

  private BpmnAntiPatternRule findRule(String ruleId) {
    for (BpmnAntiPatternRule rule : allRules) {
      if (rule.spec().ruleId().equals(ruleId)) {
        return rule;
      }
    }
    return null;
  }

  private BpmnFindingEntity loadFindingForEnv(UUID envId, UUID findingId) {
    BpmnFindingEntity finding =
        findings
            .findById(findingId)
            .orElseThrow(() ->
                BusinessException.of(
                    ErrorCode.VALIDATION_ERROR, "Finding not found: " + findingId));
    BpmnReviewEntity review =
        reviews
            .findById(finding.getReviewId())
            .orElseThrow(
                () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Parent review not found"));
    if (!review.getEnvironmentId().equals(envId)) {
      throw BusinessException.of(ErrorCode.ACCESS_DENIED, "Finding not in environment");
    }
    return finding;
  }

  private String loadOriginalXml(UUID envId, UUID findingId) {
    BpmnFindingEntity finding = loadFindingForEnv(envId, findingId);
    BpmnReviewEntity review =
        reviews
            .findById(finding.getReviewId())
            .orElseThrow(
                () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Review not found"));
    if (review.getProcessDefinitionVersionId() != null) {
      ProcessDefinitionVersionEntity version =
          versions
              .findById(review.getProcessDefinitionVersionId())
              .orElseThrow(() ->
                  BusinessException.of(
                      ErrorCode.VALIDATION_ERROR,
                      "Version not found: " + review.getProcessDefinitionVersionId()));
      return version.getBpmnContent();
    }
    String raw = review.getRawBpmnXml();
    if (raw == null || raw.isBlank()) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "BPMN XML not found in review");
    }
    return raw;
  }

  /** Chèn marker có findingId để frontend scroll tới và highlight. */
  private static String injectTodoMarker(String xml, BpmnFindingEntity finding) {
    if (finding.getElementId() == null || finding.getElementId().isBlank()) return xml;

    String idStr = "id=\"" + finding.getElementId() + "\"";
    int idx = xml.indexOf(idStr);
    if (idx == -1) return xml;

    int tagStart = xml.lastIndexOf("<", idx);
    if (tagStart == -1) return xml;

    String safeTitle = sanitizeForXmlComment(finding.getTitle());
    String safePatch =
        sanitizeForXmlComment(
            finding.getSuggestedPatch() == null ? "" : finding.getSuggestedPatch());
    if (safePatch.length() > 200) {
      safePatch = safePatch.substring(0, 200) + "…";
    }

    String marker =
        "<!-- TODO[FINDING:"
            + finding.getId()
            + "]: "
            + safeTitle
            + (safePatch.isEmpty() ? "" : " | Gợi ý: " + safePatch)
            + " -->\n";

    return xml.substring(0, tagStart) + marker + xml.substring(tagStart);
  }

  /** Xoá comment TODO[FINDING:<id>] khỏi XML sau khi patch xong. */
  private static String removeTodoMarker(String xml, UUID findingId) {
    String marker = "TODO[FINDING:" + findingId + "]";
    int idx = xml.indexOf(marker);
    if (idx == -1) return xml;

    int commentStart = xml.lastIndexOf("<!--", idx);
    int commentEnd = xml.indexOf("-->", idx);
    if (commentStart == -1 || commentEnd == -1) return xml;

    int afterEnd = commentEnd + 3;
    // Xoá luôn newline trailing để không để lại dòng trắng
    if (afterEnd < xml.length() && xml.charAt(afterEnd) == '\n') {
      afterEnd++;
    }

    return xml.substring(0, commentStart) + xml.substring(afterEnd);
  }

  /** XML comment không cho phép "--" bên trong; cũng cấm newline gây rối display. */
  private static String sanitizeForXmlComment(String s) {
    if (s == null || s.isBlank()) return "";
    return s.replace("--", "- -").replaceAll("\\s+", " ").trim();
  }
}
