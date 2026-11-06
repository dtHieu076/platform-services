package com.workflowplatform.core.selfhealing.pipeline.agent.criteria;

import com.workflowplatform.core.incident.repository.IncidentRepository;
import com.workflowplatform.core.job.repository.JobProjectionRepository;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import com.workflowplatform.core.selfhealing.domain.entity.*;
import com.workflowplatform.core.selfhealing.domain.enums.AgentOutcome;
import com.workflowplatform.core.selfhealing.domain.enums.StepType;
import com.workflowplatform.core.selfhealing.domain.vo.AgentReport;
import com.workflowplatform.core.selfhealing.integration.processinstance.ProcessInstanceStateSourcePort;
import com.workflowplatform.core.selfhealing.integration.workersession.WorkerSessionSourcePort;
import com.workflowplatform.core.selfhealing.repository.*;
import com.workflowplatform.core.shared.port.ClockPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.util.*;

@Component
@RequiredArgsConstructor
public class CriteriaLibrary {

    public enum Outcome {
        PASS, FAIL, UNKNOWN
    }

    public record CriterionResult(String type, Map<String, Object> args, Outcome outcome,
            Map<String, Object> data) {
        public CriterionResult {
            args = args == null ? Map.of() : Map.copyOf(args);
            data = data == null ? Map.of() : Map.copyOf(data);
        }
    }

    public record FinishCheck(boolean ok, String reason) {
        public static FinishCheck accept() {
            return new FinishCheck(true, null);
        }

        public static FinishCheck reject(String r) {
            return new FinishCheck(false, r);
        }
    }

    private final IncidentRepository incidents;
    private final ProcessInstanceRepository instances;
    private final ProcessInstanceStateSourcePort instanceStates;
    private final WorkerSessionSourcePort workers;
    private final JobProjectionRepository jobProjections;
    private final FailureRepository failures;
    private final ClockPort clock;

    public List<CriterionResult> grade(List<Map<String, Object>> specs, FailureEntity failure) {
        return specs.stream().map(s -> evaluate(s, failure)).toList();
    }

    @SuppressWarnings("unchecked")
    public CriterionResult evaluate(Map<String, Object> spec, FailureEntity failure) {
        String type = String.valueOf(spec.get("type"));
        Map<String, Object> args = spec.get("args") instanceof Map<?, ?> m
                ? (Map<String, Object>) m
                : Map.of();
        Outcome outcome;
        try {
            outcome = switch (type) {
                case "INCIDENT_CLOSED" -> incidentClosed(args);
                case "ELEMENT_PROGRESSED" -> elementProgressed(args);
                case "JOB_COMPLETED" -> jobCompleted(args);
                case "INSTANCE_FINISHED" -> instanceFinished(args);
                case "NO_RECURRENCE" -> noRecurrence(args);
                case "WORKER_HEALTHY" -> workerHealthy(args);
                default -> Outcome.UNKNOWN;
            };
        } catch (Exception e) {
            outcome = Outcome.UNKNOWN;
        }
        return new CriterionResult(type, args, outcome, Map.of());
    }

    /**
     * FinishGate.
     * RESOLVED_VERIFIED / NO_ACTION_NEEDED chỉ được chấp nhận khi:
     *  - có step check_success_criteria SAU lần ghi cuối,
     *  - step đó báo allPass = true,
     *  - không có UNKNOWN,
     *  - mọi evidenceRef trong báo cáo tồn tại trong phiên.
     * Payload `verification` do LLM khai KHÔNG được dùng làm bằng chứng.
     */
    public FinishCheck finishCheck(AgentSessionEntity session,
            List<AgentStepEntity> history,
            AgentReport report) {

        if (report.outcome() != AgentOutcome.RESOLVED_VERIFIED
                && report.outcome() != AgentOutcome.NO_ACTION_NEEDED) {
            return FinishCheck.accept();
        }

        int lastWriteSeq = history.stream()
                .filter(s -> s.getType() == StepType.TOOL_RESULT
                        && s.getToolResultJson() != null
                        && "executed".equals(s.getToolResultJson().get("status")))
                .mapToInt(AgentStepEntity::getSeq).max().orElse(0);

        AgentStepEntity lastCheck = history.stream()
                .filter(s -> s.getType() == StepType.TOOL_RESULT
                        && "check_success_criteria".equals(s.getToolName()))
                .max(Comparator.comparingInt(AgentStepEntity::getSeq))
                .orElse(null);

        if (lastCheck == null) {
            return FinishCheck.reject("no_criteria_check_performed");
        }
        if (lastCheck.getSeq() <= lastWriteSeq) {
            return FinishCheck.reject("no_check_after_last_action");
        }
        Map<String, Object> result = lastCheck.getToolResultJson() == null
                ? Map.of()
                : lastCheck.getToolResultJson();
        if (!Boolean.TRUE.equals(result.get("allPass"))) {
            return FinishCheck.reject("criteria_not_all_pass");
        }
        if (hasUnknownOutcome(result)) {
            return FinishCheck.reject("criteria_unknown_outcome");
        }

        Set<String> refs = history.stream()
                .map(AgentStepEntity::getEvidenceRef)
                .filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());
        for (String r : report.rootCause().evidenceRefs()) {
            if (!refs.contains(r))
                return FinishCheck.reject("unknown_evidence:" + r);
        }
        return FinishCheck.accept();
    }

    @SuppressWarnings("unchecked")
    private static boolean hasUnknownOutcome(Map<String, Object> result) {
        Object raw = result.get("results");
        if (!(raw instanceof List<?> list))
            return false;
        return list.stream()
                .filter(x -> x instanceof Map)
                .map(x -> (Map<String, Object>) x)
                .anyMatch(m -> "UNKNOWN".equals(String.valueOf(m.get("outcome"))));
    }

    // --- criteria impl ---

    private Outcome incidentClosed(Map<String, Object> args) {
        UUID id = uuid(args.get("instanceId"));
        if (id == null)
            return Outcome.UNKNOWN;
        return incidents.findByProcessInstanceIdAndStatus(id, "open").isEmpty()
                ? Outcome.PASS
                : Outcome.FAIL;
    }

    private Outcome elementProgressed(Map<String, Object> args) {
        UUID id = uuid(args.get("instanceId"));
        String element = str(args.get("elementId"));
        if (id == null || element == null)
            return Outcome.UNKNOWN;
        var active = instanceStates.getActiveElements(id);
        return active.stream().noneMatch(a -> element.equals(a.elementId()))
                ? Outcome.PASS
                : Outcome.FAIL;
    }

    private Outcome jobCompleted(Map<String, Object> args) {
        UUID instance = uuid(args.get("instanceId"));
        if (instance == null)
            return Outcome.UNKNOWN;
        boolean completed = !jobProjections
                .findByProcessInstanceIdAndStatusIn(instance, List.of("completed"))
                .isEmpty();
        return completed ? Outcome.PASS : Outcome.FAIL;
    }

    private Outcome instanceFinished(Map<String, Object> args) {
        UUID id = uuid(args.get("instanceId"));
        if (id == null)
            return Outcome.UNKNOWN;
        return instances.findById(id)
                .map(i -> {
                    String st = String.valueOf(i.getStatus()).toLowerCase();
                    return ("completed".equals(st) || "terminated".equals(st))
                            ? Outcome.PASS
                            : Outcome.FAIL;
                }).orElse(Outcome.UNKNOWN);
    }

    private Outcome noRecurrence(Map<String, Object> args) {
        String fp = str(args.get("fingerprint"));
        int window = args.get("windowMinutes") instanceof Number n ? n.intValue() : 30;
        if (fp == null)
            return Outcome.UNKNOWN;
        long count = failures.countByFingerprintAndDetectedAtAfter(
                fp, clock.now().minus(Duration.ofMinutes(window)));
        return count == 0 ? Outcome.PASS : Outcome.FAIL;
    }

    private Outcome workerHealthy(Map<String, Object> args) {
        String workerId = str(args.get("workerId"));
        if (workerId == null)
            return Outcome.UNKNOWN;
        var opt = workers.findByWorkerId(workerId);
        if (opt.isEmpty())
            return Outcome.FAIL;
        var w = opt.get();
        if (w.lastHeartbeat() == null)
            return Outcome.UNKNOWN;
        return Duration.between(w.lastHeartbeat(), clock.now()).toMinutes() < 2
                ? Outcome.PASS
                : Outcome.FAIL;
    }

    private static UUID uuid(Object o) {
        if (o == null)
            return null;
        try {
            return UUID.fromString(String.valueOf(o));
        } catch (Exception e) {
            return null;
        }
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }
}