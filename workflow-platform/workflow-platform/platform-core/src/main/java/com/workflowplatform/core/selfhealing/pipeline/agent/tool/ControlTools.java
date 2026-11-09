package com.workflowplatform.core.selfhealing.pipeline.agent.tool;

import com.workflowplatform.core.selfhealing.domain.enums.*;
import com.workflowplatform.core.selfhealing.domain.vo.AgentReport;
import java.util.*;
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
                        "Wait N seconds before re-checking (max 600). Use after a write to let the system converge.",
                                ToolKind.CONTROL, RiskTier.LOW,
                        Set.of(), false, 5, 500)
                        .withSchema(AgentTool.jsonSchema("""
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
                        "Ask operator a question when tools can't retrieve the answer. Session moves to WAITING_HUMAN.",
                                ToolKind.CONTROL, RiskTier.LOW,
                        Set.of(), false, 5, 500)
                        .withSchema(AgentTool.jsonSchema("""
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
                    return AgentTool.ToolResult.control(
                            new AgentTool.Directive.Ask(question, options));
                });
    }

    @Bean
    AgentTool writeNote() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "write_note",
                        "Record a hypothesis or progress note in session memory.",
                                ToolKind.CONTROL, RiskTier.LOW,
                        Set.of(), false, 5, 300)
                        .withSchema(AgentTool.jsonSchema("""
                                {"type":"object","properties":{"text":{"type":"string"}},
                                 "required":["text"]}
                                """)),
                (ctx, args) -> {
                    String text = AgentTool.strArg(args, "text", null);
                    if (text == null || text.isBlank()) {
                        return AgentTool.ToolResult.error("TEXT_REQUIRED");
                    }
                    return AgentTool.ToolResult.control(
                            new AgentTool.Directive.Note(text));
                });
    }

    @Bean
    AgentTool finish() {
        return new AgentTool.SimpleTool(
                AgentTool.ToolSpec.of(
                        "finish",
                        "Finish the session with a report. RESOLVED_VERIFIED requires check_success_criteria "
                                        + "AFTER the last write with all criteria PASS. Use HANDED_OFF when escalation is needed.",
                        ToolKind.CONTROL, RiskTier.LOW,
                        Set.of(), false, 10, 2000)
                        .withSchema(AgentTool.jsonSchema("""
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
                                "INVALID_OUTCOME: " + outcomeRaw
                                        + " (allowed: RESOLVED_VERIFIED, MITIGATED_UNVERIFIED, HANDED_OFF, NO_ACTION_NEEDED)");
                    }
                    AgentReport report = buildReport(outcome, args);
                    return AgentTool.ToolResult.control(
                            new AgentTool.Directive.Finish(report));
                });
    }

    // ── Map→typed conversion một lần duy nhất ──

    private static AgentReport buildReport(AgentOutcome outcome, Map<String, Object> args) {
        Map<String, Object> rootRaw = AgentTool.mapArg(args, "rootCause");
        var root = new AgentReport.RootCause(
                AgentTool.strArg(rootRaw, "summary", ""),
                AgentTool.listArg(rootRaw, "evidenceRefs"));

        var actions = AgentTool.listMapArg(args, "actionsTaken").stream()
                .map(m -> new AgentReport.ActionTaken(
                        AgentTool.strArg(m, "toolName", ""),
                        AgentTool.mapArg(m, "params"),
                        AgentTool.mapArg(m, "result"),
                        AgentTool.strArg(m, "policyDecision", "")))
                .toList();

        var criteria = AgentTool.listMapArg(args, "verification").stream()
                .map(m -> new AgentReport.CriterionResult(
                        AgentTool.strArg(m, "type", ""),
                        AgentTool.mapArg(m, "args"),
                        AgentTool.strArg(m, "outcome", "UNKNOWN")))
                .toList();
        boolean allPass = !criteria.isEmpty()
                && criteria.stream().allMatch(c -> "PASS".equals(c.outcome()));

        AgentReport.CatalogSuggestion catalog = null;
        Map<String, Object> catRaw = AgentTool.mapArg(args, "catalogSuggestion");
        if (!catRaw.isEmpty()) {
            String code = AgentTool.strArg(catRaw, "code", "").trim();
            if (!code.isEmpty()) {
                catalog = new AgentReport.CatalogSuggestion(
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