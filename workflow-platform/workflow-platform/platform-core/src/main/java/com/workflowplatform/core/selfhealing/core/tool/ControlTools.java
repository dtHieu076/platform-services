package com.workflowplatform.core.selfhealing.core.tool;

import com.workflowplatform.core.selfhealing.domain.agent.enums.AgentOutcome;
import com.workflowplatform.core.selfhealing.domain.agent.enums.RiskTier;
import com.workflowplatform.core.selfhealing.domain.agent.enums.ToolKind;
import com.workflowplatform.core.selfhealing.domain.agent.vo.AgentReport;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/* 4 tool điều khiển: wait_and_check, ask_human, write_note, finish. */

@Configuration
public class ControlTools {

  @Bean
  AgentTool waitAndCheck() {
    return new AgentTool.SimpleTool(
        AgentTool.ToolSpec.of(
                "wait_and_check",
                "Wait N seconds before re-checking (max 600). Use after a write to let the system"
                    + " converge.",
                ToolKind.CONTROL,
                RiskTier.LOW,
                Set.of(),
                false,
                5,
                500)
            .withSchema(
                AgentTool.jsonSchema(
                    """
                    {"type":"object","properties":{
                      "seconds":{"type":"integer","minimum":1,"maximum":600},
                      "check":{"type":["string","null"],"nullable":true}},
                             "required":["seconds"]}
                    """)),
        (ctx, args) -> {
          int seconds = AgentTool.intArg(args, "seconds", 30);
          String check = AgentTool.strArg(args, "check", "re-check failure state");
          return AgentTool.ToolResult.control(
              new AgentTool.Directive.Wait(Math.max(1, seconds), check));
        });
  }

  @Bean
  AgentTool askHuman() {
    return new AgentTool.SimpleTool(
        AgentTool.ToolSpec.of(
                "ask_human",
                "Ask operator a question when tools can't retrieve the answer. Session moves to"
                    + " WAITING_HUMAN.",
                ToolKind.CONTROL,
                RiskTier.LOW,
                Set.of(),
                false,
                5,
                500)
            .withSchema(
                AgentTool.jsonSchema(
                    """
                    {"type":"object","properties":{
                      "question":{"type":"string"},
                      "options":{"type":"array","items":{"type":"string"}}},
                     "required":["question"]}
                    """)),
        (ctx, args) -> {
          String question = AgentTool.strArg(args, "question", null);
          if (question == null || question.isBlank()) {
            return AgentTool.ToolResult.error("QUESTION_REQUIRED");
          }
          List<String> options = AgentTool.listArg(args, "options");
          return AgentTool.ToolResult.control(new AgentTool.Directive.Ask(question, options));
        });
  }

  @Bean
  AgentTool writeNote() {
    return new AgentTool.SimpleTool(
        AgentTool.ToolSpec.of(
                "write_note",
                "Record a hypothesis or progress note in session memory.",
                ToolKind.CONTROL,
                RiskTier.LOW,
                Set.of(),
                false,
                5,
                300)
            .withSchema(
                AgentTool.jsonSchema(
                    """
                    {"type":"object","properties":{"text":{"type":"string"}},
                     "required":["text"]}
                    """)),
        (ctx, args) -> {
          String text = AgentTool.strArg(args, "text", null);
          if (text == null || text.isBlank()) {
            return AgentTool.ToolResult.error("TEXT_REQUIRED");
          }
          return AgentTool.ToolResult.control(new AgentTool.Directive.Note(text));
        });
  }

  @Bean
  AgentTool finish() {
    return new AgentTool.SimpleTool(
        AgentTool.ToolSpec.of(
                "finish",
                "Finish the session with a report. RESOLVED_VERIFIED requires"
                    + " check_success_criteria AFTER the last write with all criteria PASS. Use"
                    + " HANDED_OFF when escalation is needed.",
                ToolKind.CONTROL,
                RiskTier.LOW,
                Set.of(),
                false,
                10,
                2000)
            .withSchema(
                AgentTool.jsonSchema(
                    """
                    {"type":"object","properties":{
                      "outcome":{"type":"string","enum":[
                        "RESOLVED_VERIFIED","MITIGATED_UNVERIFIED","HANDED_OFF","NO_ACTION_NEEDED"]},
                      "summary":{"type":"string"},
                      "rootCause":{
                                "type":["object","null"],
                        "nullable":true,
                        "properties":{
                          "summary":{"type":"string"},
                          "evidenceRefs":{"type":"array","items":{"type":"string"}}}},
                      "actionsTaken":{"type":["array","null"],"nullable":true,
                        "items":{"type":"object"}},
                      "verification":{"type":["array","null"],"nullable":true,
                        "items":{"type":"object"}},
                      "followUp":{"type":["array","null"],"nullable":true,
                        "items":{"type":"string"}},
                      "catalogSuggestion":{"type":["object","null"],"nullable":true}},
                     "required":["outcome","summary"]}
                    """)),
        (ctx, args) -> {
          String outcomeRaw = AgentTool.strArg(args, "outcome", "HANDED_OFF");
          AgentOutcome outcome;
          try {
            outcome = AgentOutcome.valueOf(outcomeRaw.toUpperCase(Locale.ROOT));
          } catch (IllegalArgumentException ex) {
            return AgentTool.ToolResult.error(
                "INVALID_OUTCOME: "
                    + outcomeRaw
                    + " (allowed: RESOLVED_VERIFIED, MITIGATED_UNVERIFIED, HANDED_OFF,"
                    + " NO_ACTION_NEEDED)");
          }
          AgentReport report = buildReport(outcome, args);
          return AgentTool.ToolResult.control(new AgentTool.Directive.Finish(report));
        });
  }

  @Bean
  AgentTool makePlan() {
    return new AgentTool.SimpleTool(
        AgentTool.ToolSpec.of(
                "make_plan",
                "Create an ordered plan before acting. Call when investigation reveals a "
                    + "multi-step fix. Cannot create a new plan while one is ACTIVE — "
                    + "call abandon_plan first.",
                ToolKind.CONTROL,
                RiskTier.LOW,
                Set.of(),
                false,
                5,
                2000)
            .withSchema(
                AgentTool.jsonSchema(
                    """
                    {"type":"object","properties":{
                      "rationale":{"type":"string"},
                      "steps":{"type":"array","minItems":1,"items":{
                        "type":"object",
                        "properties":{
                          "description":{"type":"string"},
                          "expectedTool":{"type":"string"},
                          "expectedParams":{"type":"object"}},
                        "required":["description"]}}},
                     "required":["rationale","steps"]}
                    """)),
        (ctx, args) -> {
          String rationale = AgentTool.strArg(args, "rationale", null);
          if (rationale == null || rationale.isBlank()) {
            return AgentTool.ToolResult.error("RATIONALE_REQUIRED");
          }
          List<Map<String, Object>> raw = AgentTool.listMapArg(args, "steps");
          if (raw.isEmpty()) {
            return AgentTool.ToolResult.error("STEPS_REQUIRED");
          }
          List<AgentTool.Directive.Plan.PlanStepSpec> steps = new ArrayList<>();
          for (var m : raw) {
            steps.add(
                new AgentTool.Directive.Plan.PlanStepSpec(
                    AgentTool.strArg(m, "description", ""),
                    AgentTool.strArg(m, "expectedTool", null),
                    AgentTool.mapArg(m, "expectedParams")));
          }
          return AgentTool.ToolResult.control(new AgentTool.Directive.Plan(rationale, steps));
        });
  }

  @Bean
  AgentTool updatePlanStep() {
    return new AgentTool.SimpleTool(
        AgentTool.ToolSpec.of(
                "update_plan_step",
                "Mark a plan step as IN_PROGRESS/DONE/FAILED/SKIPPED and record its outcome.",
                ToolKind.CONTROL,
                RiskTier.LOW,
                Set.of(),
                false,
                5,
                1000)
            .withSchema(
                AgentTool.jsonSchema(
                    """
                    {"type":"object","properties":{
                      "stepIndex":{"type":"integer","minimum":0},
                      "status":{"type":"string","enum":["IN_PROGRESS","DONE","FAILED","SKIPPED"]},
                      "outcome":{"type":"string"},
                      "evidenceRefs":{"type":"array","items":{"type":"string"}}},
                     "required":["stepIndex","status"]}
                    """)),
        (ctx, args) -> {
          int index = AgentTool.intArg(args, "stepIndex", -1);
          if (index < 0) {
            return AgentTool.ToolResult.error("STEP_INDEX_REQUIRED");
          }
          String status = AgentTool.strArg(args, "status", null);
          if (status == null || status.isBlank()) {
            return AgentTool.ToolResult.error("STATUS_REQUIRED");
          }
          return AgentTool.ToolResult.control(
              new AgentTool.Directive.PlanStepUpdate(
                  index,
                  status.toUpperCase(Locale.ROOT),
                  AgentTool.strArg(args, "outcome", null),
                  AgentTool.listArg(args, "evidenceRefs")));
        });
  }

  @Bean
  AgentTool abandonPlan() {
    return new AgentTool.SimpleTool(
        AgentTool.ToolSpec.of(
                "abandon_plan",
                "Abandon the ACTIVE plan when a better approach is found. Then create a new plan.",
                ToolKind.CONTROL,
                RiskTier.LOW,
                Set.of(),
                false,
                5,
                500)
            .withSchema(
                AgentTool.jsonSchema(
                    """
                    {"type":"object","properties":{"reason":{"type":"string"}},
                     "required":["reason"]}
                    """)),
        (ctx, args) -> {
          String reason = AgentTool.strArg(args, "reason", null);
          if (reason == null || reason.isBlank()) {
            return AgentTool.ToolResult.error("REASON_REQUIRED");
          }
          return AgentTool.ToolResult.control(new AgentTool.Directive.AbandonPlan(reason));
        });
  }

  // ── Map→typed conversion một lần duy nhất ──

  private static AgentReport buildReport(AgentOutcome outcome, Map<String, Object> args) {
    Map<String, Object> rootRaw = AgentTool.mapArg(args, "rootCause");
    var root =
        new AgentReport.RootCause(
            AgentTool.strArg(rootRaw, "summary", ""), AgentTool.listArg(rootRaw, "evidenceRefs"));

    var actions =
        AgentTool.listMapArg(args, "actionsTaken").stream()
            .map(m ->
                new AgentReport.ActionTaken(
                    AgentTool.strArg(m, "toolName", ""),
                    AgentTool.mapArg(m, "params"),
                    AgentTool.mapArg(m, "result"),
                    AgentTool.strArg(m, "policyDecision", "")))
            .toList();

    var criteria =
        AgentTool.listMapArg(args, "verification").stream()
            .map(m ->
                new AgentReport.CriterionResult(
                    AgentTool.strArg(m, "type", ""),
                    AgentTool.mapArg(m, "args"),
                    AgentTool.strArg(m, "outcome", "UNKNOWN")))
            .toList();
    boolean allPass =
        !criteria.isEmpty() && criteria.stream().allMatch(c -> "PASS".equals(c.outcome()));

    AgentReport.CatalogSuggestion catalog = null;
    Map<String, Object> catRaw = AgentTool.mapArg(args, "catalogSuggestion");
    if (!catRaw.isEmpty()) {
      String code = AgentTool.strArg(catRaw, "code", "").trim();
      if (!code.isEmpty()) {
        catalog =
            new AgentReport.CatalogSuggestion(
                code,
                AgentTool.mapArg(catRaw, "matchConditions"),
                AgentTool.strArg(catRaw, "businessMeaning", ""),
                AgentTool.strArg(catRaw, "severity", "MEDIUM"),
                AgentTool.strArg(catRaw, "handlingPlan", ""),
                AgentTool.mapArg(catRaw, "playbook"));
      }
    }

    return new AgentReport(
        outcome,
        AgentTool.strArg(args, "summary", ""),
        root,
        actions,
        new AgentReport.Verification(criteria, allPass),
        AgentTool.listArg(args, "followUp"),
        catalog);
  }
}
