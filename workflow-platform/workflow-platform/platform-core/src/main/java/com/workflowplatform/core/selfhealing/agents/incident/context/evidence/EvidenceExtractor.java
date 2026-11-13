package com.workflowplatform.core.selfhealing.agents.incident.context.evidence;

import com.workflowplatform.core.selfhealing.domain.incident.enums.EvidenceGroup;
import com.workflowplatform.core.selfhealing.domain.incident.vo.FailureContext;
import com.workflowplatform.core.selfhealing.domain.incident.vo.Finding;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

public interface EvidenceExtractor {

  EvidenceGroup supportedGroup();

  List<Finding> extract(FailureContext ctx);

  /** Sinh evidenceId deterministic từ (group, content) */
  default String computeEvidenceId(EvidenceGroup group, String content) {
    try {
      String raw = group.name() + ":" + (content == null ? "" : content);
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
      return "F-" + HexFormat.of().formatHex(digest).substring(0, 12);
    } catch (Exception e) {
      return "F-unknown";
    }
  }
}
