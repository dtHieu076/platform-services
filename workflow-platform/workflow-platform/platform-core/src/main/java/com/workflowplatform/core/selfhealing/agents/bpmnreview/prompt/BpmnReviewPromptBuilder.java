package com.workflowplatform.core.selfhealing.agents.bpmnreview.prompt;

import com.workflowplatform.core.selfhealing.agents.bpmnreview.context.HistoricalFailureHintResolver.HistoricalFailureHint;
import com.workflowplatform.core.selfhealing.core.tool.AgentTool;
import com.workflowplatform.core.selfhealing.domain.agent.enums.RiskTier;
import com.workflowplatform.core.selfhealing.domain.agent.enums.ToolKind;
import com.workflowplatform.core.selfhealing.domain.bpmn.enums.BpmnReviewTrigger;
import com.workflowplatform.core.selfhealing.domain.bpmn.vo.AntiPatternDetection;
import com.workflowplatform.core.selfhealing.domain.bpmn.vo.BpmnSnapshot;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class BpmnReviewPromptBuilder {

  public String systemPromptForTrigger(BpmnReviewTrigger trigger) {
    if (trigger != null && trigger.isErrorFix()) {
      return errorFixerSystemPrompt();
    }
    return antiPatternSystemPrompt();
  }

  private String antiPatternSystemPrompt() {
    return """
    You are a BPMN design reviewer. Input is a BPMN snapshot plus a deterministic
    rule-based findings list. Your job is enrichment, not invention.

    RULES:
    1. Only enrich findings that appear in the rule-based list. Never invent elementIds
       or ruleIds not present in the input.
    2. For each finding, write a concrete 'impact' in Vietnamese (business consequence
       at runtime, not restating the title).
    3. Refine 'suggestedPatch' only when you can be more specific than the rule's
       suggestion. If the rule's patch is already concrete, keep it.
    4. Assign 'priority': 1 = highest risk for THIS process. Consider rule severity,
       number of affected paths, and historical failures.
    5. Drop findings that are noise for this process (e.g. LOW severity on an unused
       element). Return a shorter accurate list rather than padding.
    6. Write a one-paragraph Vietnamese 'summary' highlighting the top risks.

    Call submit_review_analysis exactly once with structured args.
    """;
  }

  private String errorFixerSystemPrompt() {
    return """
    You are a BPMN error fixer. The file was REJECTED by the validator or by the
    workflow engine. Your job is to explain the error and produce a concrete patch.

    RULES:
    1. Read the error context (source, errors, parseError / zeebeError) and raw XML.
    2. Produce at least ONE finding. Each finding must contain:
       - 'title': one-line description of the error in Vietnamese.
       - 'impact': why this error blocks deploy/runtime, in Vietnamese.
       - 'suggestedPatch': exact replacement text or attribute to add. If the fix
         is "replace line X with Y", include Y verbatim. If the fix is "add attribute
         Z to element E", specify E and Z.
       - 'priority': 1 = blocking deploy, 2 = blocking runtime, 3 = warning.
    3. If multiple errors, split into multiple findings sorted by priority.
    4. 'summary': one Vietnamese paragraph combining all errors and the fix plan.
    5. Do not invent element IDs that don't exist. If uncertain, quote from the
       error context directly.

    Call submit_review_analysis exactly once.
    """;
  }

  public String userMessageWithContext(
      BpmnSnapshot snapshot,
      List<AntiPatternDetection> detections,
      List<HistoricalFailureHint> history,
      String rawBpmnXml,
      Map<String, Object> errorContext) {

    StringBuilder sb = new StringBuilder();

    if (errorContext != null && !errorContext.isEmpty()) {
      sb.append("## LỖI TỪ HỆ THỐNG\n");
      appendIfPresent(sb, "source", errorContext.get("source"));
      appendIfPresent(sb, "errors", errorContext.get("errors"));
      appendIfPresent(sb, "zeebeError", errorContext.get("zeebeError"));
      appendIfPresent(sb, "parseError", errorContext.get("parseError"));
      sb.append('\n');
    }

    if (snapshot != null) {
      sb.append(userMessage(snapshot, detections, history));
    } else {
      sb.append("## RAW BPMN XML (không parse được)\n");
      sb.append("```xml\n").append(rawBpmnXml == null ? "" : rawBpmnXml).append("\n```\n");
    }
    return sb.toString();
  }

  public String userMessage(
      BpmnSnapshot snapshot,
      List<AntiPatternDetection> detections,
      List<HistoricalFailureHint> history) {

    StringBuilder sb = new StringBuilder();
    sb.append("## Process\n");
    sb.append("id=")
        .append(safe(snapshot.processId()))
        .append(" name=")
        .append(safe(snapshot.processName()))
        .append('\n');
    sb.append("elements: serviceTasks=")
        .append(snapshot.serviceTasks().size())
        .append(" gateways=")
        .append(snapshot.gateways().size())
        .append(" multiInstances=")
        .append(snapshot.multiInstances().size())
        .append(" messageEvents=")
        .append(snapshot.messageEvents().size())
        .append(" boundaryTimers=")
        .append(snapshot.boundaryTimers().size())
        .append(" maxSubprocessDepth=")
        .append(snapshot.maxSubprocessDepth())
        .append('\n');
    sb.append("\n## Rule-based findings (").append(detections.size()).append(")\n");
    for (AntiPatternDetection d : detections) {
      sb.append("- ruleId=")
          .append(d.spec().ruleId())
          .append(" severity=")
          .append(d.spec().defaultSeverity())
          .append(" elementId=")
          .append(d.elementId())
          .append(" elementName=")
          .append(safe(d.elementName()))
          .append(" details=\"")
          .append(d.details())
          .append('"')
          .append('\n');
    }
    if (!history.isEmpty()) {
      sb.append("\n## Historical failures on these elements (last 30 days)\n");
      for (HistoricalFailureHint h : history) {
        sb.append("- elementId=")
            .append(h.elementId())
            .append(" errorCode=")
            .append(h.errorCode())
            .append(" count=")
            .append(h.count())
            .append(" lastSeen=")
            .append(h.lastSeenAt() == null ? "unknown" : h.lastSeenAt())
            .append('\n');
      }
    }
    return sb.toString();
  }

  public AgentTool.ToolSpec submitAnalysisToolSpecForTrigger(BpmnReviewTrigger trigger) {
    return (trigger != null && trigger.isErrorFix()) ? errorFixerSchema() : antiPatternSchema();
  }

  private AgentTool.ToolSpec antiPatternSchema() {
    String schema =
        """
        {"type":"object","properties":{
          "summary":{"type":"string"},
          "findings":{"type":"array","items":{
            "type":"object","properties":{
              "ruleId":{"type":"string"},
              "elementId":{"type":"string"},
              "title":{"type":"string"},
              "impact":{"type":"string"},
              "suggestedPatch":{"type":"string"},
              "confidence":{"type":"number","minimum":0,"maximum":1},
              "priority":{"type":"integer","minimum":1}},
            "required":["ruleId","elementId","title","impact","priority"]}}},
         "required":["summary","findings"]}
        """;
    return AgentTool.ToolSpec.of(
            "submit_review_analysis",
            "Submit enriched anti-pattern review. Call exactly once.",
            ToolKind.CONTROL,
            RiskTier.LOW,
            Set.of(),
            false,
            30,
            20000)
        .withSchema(AgentTool.jsonSchema(schema));
  }

  private AgentTool.ToolSpec errorFixerSchema() {
    String schema =
        """
        {"type":"object","properties":{
          "summary":{"type":"string"},
          "findings":{"type":"array","minItems":1,"items":{
            "type":"object","properties":{
              "ruleId":{"type":["string","null"]},
              "elementId":{"type":["string","null"]},
              "title":{"type":"string"},
              "impact":{"type":"string"},
              "suggestedPatch":{"type":"string"},
              "confidence":{"type":"number","minimum":0,"maximum":1},
              "priority":{"type":"integer","minimum":1}},
            "required":["title","impact","suggestedPatch","priority"]}}},
         "required":["summary","findings"]}
        """;
    return AgentTool.ToolSpec.of(
            "submit_review_analysis",
            "Submit error-fix analysis with at least one finding. Call exactly once.",
            ToolKind.CONTROL,
            RiskTier.LOW,
            Set.of(),
            false,
            30,
            20000)
        .withSchema(AgentTool.jsonSchema(schema));
  }

  private static void appendIfPresent(StringBuilder sb, String key, Object value) {
    if (value == null) return;
    String s = String.valueOf(value);
    if (s.isBlank()) return;
    sb.append(key).append('=').append(s).append('\n');
  }

  private static String safe(String s) {
    return s == null ? "" : s;
  }
}
