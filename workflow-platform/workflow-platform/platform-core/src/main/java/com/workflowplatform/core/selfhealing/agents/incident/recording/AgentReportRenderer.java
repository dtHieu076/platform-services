package com.workflowplatform.core.selfhealing.agents.incident.recording;

import com.workflowplatform.core.selfhealing.domain.agent.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.agent.vo.AgentReport;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureEntity;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Sinh report markdown từ session + report — dùng cho UI/ticket export. */
@Component
public class AgentReportRenderer {

  public String renderMarkdown(
      AgentSessionEntity session, FailureEntity failure, AgentReport report) {
    StringBuilder sb = new StringBuilder(1024);

    sb.append("# Incident Report — ").append(shortId(failure.getId())).append('\n');
    sb.append('\n');

    sb.append("## Summary\n");
    sb.append("- **Outcome:** ").append(report.outcome().name()).append('\n');
    sb.append("- **Failure type:** ").append(failure.getType()).append('\n');
    sb.append("- **Severity:** ").append(failure.getSeverity()).append('\n');
    sb.append("- **Process:** ").append(nullSafe(failure.getProcessDefinitionId())).append('\n');
    sb.append("- **Element:** ").append(nullSafe(failure.getElementId())).append('\n');
    sb.append("- **Job type:** ").append(nullSafe(failure.getJobType())).append('\n');
    sb.append("- **Affected instances:** ").append(failure.getAffectedInstanceCount()).append('\n');
    if (session.getStartedAt() != null && session.getEndedAt() != null) {
      long seconds = Duration.between(session.getStartedAt(), session.getEndedAt()).getSeconds();
      sb.append("- **Duration:** ").append(seconds).append("s\n");
    }
    sb.append('\n');

    if (report.summary() != null && !report.summary().isBlank()) {
      sb.append("## Analysis\n").append(report.summary()).append("\n\n");
    }

    if (report.rootCause() != null
        && report.rootCause().summary() != null
        && !report.rootCause().summary().isBlank()) {
      sb.append("## Root Cause\n").append(report.rootCause().summary()).append("\n\n");
    }

    List<AgentReport.ActionTaken> actions =
        report.actionsTaken() == null ? List.of() : report.actionsTaken();
    if (!actions.isEmpty()) {
      sb.append("## Actions Taken\n\n");
      sb.append("| # | Tool | Policy | Result |\n");
      sb.append("|---|---|---|---|\n");
      int i = 0;
      for (AgentReport.ActionTaken a : actions) {
        i++;
        String policy = a.policyDecision() == null ? "—" : a.policyDecision();
        String result = summarize(a.result());
        sb.append("| ")
            .append(i)
            .append(" | `")
            .append(nullSafe(a.toolName()))
            .append("` | ")
            .append(policy)
            .append(" | ")
            .append(result)
            .append(" |\n");
      }
      sb.append('\n');
    }

    if (report.verification() != null
        && report.verification().criteria() != null
        && !report.verification().criteria().isEmpty()) {
      sb.append("## Verification\n\n");
      for (AgentReport.CriterionResult c : report.verification().criteria()) {
        sb.append("- [")
            .append("PASS".equals(c.outcome()) ? "x" : " ")
            .append("] ")
            .append(nullSafe(c.type()))
            .append(" — ")
            .append(c.outcome())
            .append('\n');
      }
      sb.append('\n');
    }

    if (report.followUp() != null && !report.followUp().isEmpty()) {
      sb.append("## Follow-up\n");
      for (String f : report.followUp()) {
        sb.append("- ").append(f).append('\n');
      }
      sb.append('\n');
    }

    if (report.catalogSuggestion() != null) {
      sb.append("## Suggested Playbook\n");
      sb.append("- Code: `").append(report.catalogSuggestion().code()).append("`\n");
      if (report.catalogSuggestion().businessMeaning() != null) {
        sb.append("- Meaning: ").append(report.catalogSuggestion().businessMeaning()).append('\n');
      }
      if (report.catalogSuggestion().handlingPlan() != null) {
        sb.append("- Plan: ").append(report.catalogSuggestion().handlingPlan()).append('\n');
      }
      sb.append('\n');
    }

    return sb.toString();
  }

  private static String summarize(Map<String, Object> result) {
    if (result == null || result.isEmpty()) return "—";
    Object status = result.get("status");
    if (status != null) return String.valueOf(status);
    Object msg = result.get("message");
    if (msg != null) return truncate(String.valueOf(msg), 60);
    return "ok";
  }

  private static String truncate(String s, int n) {
    if (s == null) return "";
    return s.length() <= n ? s : s.substring(0, n) + "…";
  }

  private static String shortId(Object id) {
    if (id == null) return "—";
    String s = String.valueOf(id);
    return s.length() > 10 ? s.substring(0, 8) + "…" : s;
  }

  private static String nullSafe(Object v) {
    return v == null ? "—" : String.valueOf(v);
  }
}
