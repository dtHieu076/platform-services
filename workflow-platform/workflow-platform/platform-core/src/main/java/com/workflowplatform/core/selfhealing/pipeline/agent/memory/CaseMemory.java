package com.workflowplatform.core.selfhealing.pipeline.agent.memory;

import com.workflowplatform.core.selfhealing.domain.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.enums.AgentOutcome;
import com.workflowplatform.core.selfhealing.repository.AgentSessionRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import java.util.*;

/* Tìm ca tương tự + precedent cho PolicyGate L2. Chỉ ca RESOLVED_VERIFIED. */

@Component
@RequiredArgsConstructor
public class CaseMemory {

    private final AgentSessionRepository sessions;

    public List<Map<String, Object>> searchSimilar(UUID envId, String fingerprint,
            UUID processDefinitionId, String elementId, int limit) {
        if (envId == null || fingerprint == null)
            return List.of();
        return sessions.findVerifiedByEnvAndFingerprint(
                        envId, fingerprint, AgentOutcome.RESOLVED_VERIFIED,
                        PageRequest.of(0, Math.max(1, limit)))
                .stream()
                .map(this::toView)
                .toList();
    }

    public boolean hasVerifiedPrecedent(UUID envId, String fingerprint, String toolName) {
        if (envId == null || fingerprint == null || toolName == null)
            return false;
        return sessions.findVerifiedByEnvAndFingerprint(
                        envId, fingerprint, AgentOutcome.RESOLVED_VERIFIED, PageRequest.of(0, 20))
                .stream()
                .anyMatch(s -> reportUsedTool(s, toolName));
    }

    @SuppressWarnings("unchecked")
    private static boolean reportUsedTool(AgentSessionEntity s, String toolName) {
        if (s.getReportJson() == null)
            return false;
        Object raw = s.getReportJson().get("actionsTaken");
        if (!(raw instanceof List<?> list))
            return false;
        return list.stream()
                .filter(x -> x instanceof Map)
                .map(x -> (Map<String, Object>) x)
                .anyMatch(m -> toolName.equals(String.valueOf(m.get("toolName"))));
    }

    private Map<String, Object> toView(AgentSessionEntity s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("sessionId", s.getId().toString());
        m.put("outcome", String.valueOf(s.getOutcome()));
        m.put("endedAt", String.valueOf(s.getEndedAt()));
        m.put("summary", s.getReportJson() == null
                ? ""
                : String.valueOf(s.getReportJson().getOrDefault("summary", "")));
        return m;
    }
}