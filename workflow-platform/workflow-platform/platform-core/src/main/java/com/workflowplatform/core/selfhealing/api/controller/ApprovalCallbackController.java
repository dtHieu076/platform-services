package com.workflowplatform.core.selfhealing.api.controller;

import com.workflowplatform.core.platform.security.crypto.HmacSigner;
import com.workflowplatform.core.selfhealing.domain.incident.entity.ApprovalTokenEntity;
import com.workflowplatform.core.selfhealing.agents.incident.action.RemediationOrchestrator;
import com.workflowplatform.core.selfhealing.service.ApprovalTokenService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public callback — xác thực HMAC trong URL + token 1 lần. Không cần JWT. Cả approve và reject dùng
 * chung endpoint, phân biệt bằng query param "decision".
 */
@RestController
@RequestMapping("/api/v1/selfhealing/approvals")
@RequiredArgsConstructor
public class ApprovalCallbackController {

  private final ApprovalTokenService tokens;
  private final RemediationOrchestrator orchestrator;
  private final HmacSigner hmacSigner;
  private final ClockPort clock;

  @Value("${platform.selfhealing.approval.hmac-secret:changeme-approval-secret}")
  private String approvalSecret;

  @GetMapping("/callback")
  public ResponseEntity<String> callback(
      @RequestParam String token,
      @RequestParam UUID f,
      @RequestParam UUID r,
      @RequestParam long exp,
      @RequestParam String sig,
      @RequestParam(defaultValue = "approve") String decision,
      @RequestParam(required = false) String reason) {

    String signedPayload = f + "|" + r + "|" + exp;
    String expected = hmacSigner.sign(signedPayload, approvalSecret);
    if (!constantTimeEquals(expected, sig)) {
      throw BusinessException.of(
          ErrorCode.SELF_HEALING_APPROVAL_TOKEN_INVALID, "Invalid signature");
    }

    Optional<ApprovalTokenEntity> pending = tokens.peek(token);
    if (pending.isEmpty()
        || !pending.get().getFailureId().equals(f)
        || !pending.get().getRemediationRunId().equals(r)) {
      throw BusinessException.of(
          ErrorCode.SELF_HEALING_APPROVAL_TOKEN_INVALID, "Token does not match request");
    }

    tokens.verifyAndConsume(token, null, clock.now());

    if ("reject".equalsIgnoreCase(decision)) {
      orchestrator.rejectRun(r, null, reason == null ? "rejected via callback" : reason);
      return ResponseEntity.ok("REJECTED");
    }

    orchestrator.approveAndExecute(r, null);
    return ResponseEntity.ok("APPROVED_AND_EXECUTED");
  }

  private static boolean constantTimeEquals(String a, String b) {
    if (a == null || b == null) return false;
    if (a.length() != b.length()) return false;
    int result = 0;
    for (int i = 0; i < a.length(); i++) {
      result |= a.charAt(i) ^ b.charAt(i);
    }
    return result == 0;
  }
}
