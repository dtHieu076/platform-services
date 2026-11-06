package com.workflowplatform.core.selfhealing.domain.vo;

import com.workflowplatform.core.selfhealing.domain.enums.AgentOutcome;
import java.util.List;
import java.util.Map;

public record AgentReport(
        AgentOutcome outcome,
        String summary, // tiếng Việt, dễ hiểu
        RootCause rootCause,
        List<ActionTaken> actionsTaken,
        Verification verification,
        List<String> followUp, // việc còn lại cho dev
        CatalogSuggestion catalogSuggestion // optional
) {
    public AgentReport {
        actionsTaken = actionsTaken == null ? List.of() : List.copyOf(actionsTaken);
        followUp = followUp == null ? List.of() : List.copyOf(followUp);
    }

    public record RootCause(String summary, List<String> evidenceRefs) {
        public RootCause {
            evidenceRefs = evidenceRefs == null ? List.of() : List.copyOf(evidenceRefs);
        }
    }

    public record ActionTaken(
            String toolName, Map<String, Object> params, Map<String, Object> result,
            String policyDecision) {
        public ActionTaken {
            params = params == null ? Map.of() : Map.copyOf(params);
            result = result == null ? Map.of() : Map.copyOf(result);
        }
    }

    public record Verification(List<CriterionResult> criteria, boolean allPass) {
        public Verification {
            criteria = criteria == null ? List.of() : List.copyOf(criteria);
        }
    }

    public record CriterionResult(String type, Map<String, Object> args, String outcome) {
        public CriterionResult {
            args = args == null ? Map.of() : Map.copyOf(args);
        }
    }

    public record CatalogSuggestion(
            String code, Map<String, Object> matchConditions, String businessMeaning,
            String severity, String handlingPlan, Map<String, Object> playbook) {
        public CatalogSuggestion {
            matchConditions = matchConditions == null ? Map.of() : Map.copyOf(matchConditions);
            playbook = playbook == null ? Map.of() : Map.copyOf(playbook);
        }
    }
}