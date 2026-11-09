package com.workflowplatform.core.selfhealing.domain.entity;

import com.workflowplatform.core.selfhealing.domain.enums.*;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "agent_steps")
@Getter
@Setter
@NoArgsConstructor
public class AgentStepEntity {

    @Id
    private UUID id;
    @Column(name = "session_id", nullable = false)
    private UUID sessionId;
    @Column(name = "seq", nullable = false)
    private int seq;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 32)
    private StepType type;

    @Column(name = "role", length = 16)
    private String role; // user/assistant/system
    @Column(name = "content", columnDefinition = "TEXT")
    private String content;

    @Column(name = "tool_name", length = 64)
    private String toolName;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "tool_args_json", columnDefinition = "jsonb")
    private Map<String, Object> toolArgsJson;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "tool_result_json", columnDefinition = "jsonb")
    private Map<String, Object> toolResultJson;

    @Column(name = "evidence_ref", length = 16)
    private String evidenceRef;

    @Column(name = "policy_decision", length = 32)
    private String policyDecision;
    @Column(name = "risk_tier", length = 16)
    private String riskTier;

    @Column(name = "tokens_in")
    private Integer tokensIn;
    @Column(name = "tokens_out")
    private Integer tokensOut;
    @Column(name = "tokens_cached")
    private Integer tokensCached;
    @Column(name = "latency_ms")
    private Integer latencyMs;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "tool_calls_json", columnDefinition = "jsonb")
    private List<Map<String, Object>> toolCallsJson;
    @Column(name = "tool_call_id", length = 64)
    private String toolCallId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "tool_result_full_json", columnDefinition = "jsonb")
    private Map<String, Object> toolResultFullJson;

    @Column(name = "status", nullable = false, length = 16)
    private String status; // OK/ERROR/UNKNOWN

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public static AgentStepEntity create(
            UUID sessionId, int seq, StepType type, Instant now) {
        AgentStepEntity e = new AgentStepEntity();
        e.setId(UUID.randomUUID());
        e.setSessionId(sessionId);
        e.setSeq(seq);
        e.setType(type);
        e.setStatus("OK");
        e.setCreatedAt(now);
        return e;
    }
}